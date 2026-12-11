import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.Test;

import models.AreaEnem;
import models.CatalogoItem;
import models.Dificuldade;
import models.OrigemQuestao;
import models.Papel;
import models.Questao;
import models.RespostaQuestao;
import models.Simulado;
import models.TipoSimulado;
import models.Usuario;
import play.db.jpa.JPA;
import play.test.UnitTest;
import repositories.Dao;
import repositories.QuestaoRepository;
import repositories.RespostaQuestaoRepository;
import repositories.UsuarioRepository;

/**
 * Confere entidades e consultas contra um H2 em memória (esquema gerado pelo Hibernate só no teste).
 * No Play 1.5 cada teste confirma a transação, por isso os dados usam nomes únicos por execução.
 */
public class PersistenciaTest extends UnitTest {

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private Usuario novoUsuario() {
        return Dao.salvarEEnviar(new Usuario("Teste", "u" + unico() + "@teste.com", "hash"));
    }

    private Questao novaQuestao(String assunto) {
        Questao q = new Questao(AreaEnem.MATEMATICA, "Matemática", assunto, Dificuldade.FACIL, null,
                OrigemQuestao.EXEMPLO, null, "Enunciado " + assunto, null);
        q.adicionarAlternativa("A", "um", true);
        q.adicionarAlternativa("B", "dois", false);
        return Dao.salvarEEnviar(q);
    }

    @Test
    public void usuarioNovoEEstudanteEEmailEUnico() {
        Usuario u = novoUsuario();
        assertNotNull(u.getId());
        assertEquals(Papel.ESTUDANTE, u.getPapel());
        assertTrue(UsuarioRepository.existsByEmail(u.getEmail()));
        assertTrue(UsuarioRepository.findByEmail(u.getEmail()).isPresent());
        assertFalse(UsuarioRepository.existsByEmail("nao-existe-" + unico() + "@teste.com"));
    }

    @Test
    public void questaoGuardaAlternativasEIndicaACorreta() {
        Questao q = novaQuestao("assunto-" + unico());
        JPA.em().clear();
        Questao lida = QuestaoRepository.findById(q.getId()).get();
        assertEquals(2, lida.getAlternativas().size());
        assertEquals("A", lida.getCorreta().getLetra());
    }

    @Test
    public void idsAtivosFiltraPorAssuntoEIgnoraDesativadas() {
        String assunto = "filtro-" + unico();
        Questao ativa = novaQuestao(assunto);
        Questao inativa = novaQuestao(assunto);
        inativa.desativar();
        Dao.salvarEEnviar(inativa);
        List<Long> ids = QuestaoRepository.idsAtivos(AreaEnem.MATEMATICA, null, assunto, null, null);
        assertEquals(Arrays.asList(ativa.getId()), ids);
    }

    @Test
    public void catalogoAgrupaEContaQuestoes() {
        String assunto = "catalogo-" + unico();
        novaQuestao(assunto);
        novaQuestao(assunto);
        CatalogoItem item = null;
        for (CatalogoItem c : QuestaoRepository.catalogo()) {
            if (assunto.equals(c.assunto())) {
                item = c;
            }
        }
        assertNotNull(item);
        assertEquals(2L, item.quantidade().longValue());
    }

    @Test
    public void respostasAgregamPorAreaEUsoEUltimoErro() {
        Usuario u = novoUsuario();
        Questao q1 = novaQuestao("agg1-" + unico());
        Questao q2 = novaQuestao("agg2-" + unico());
        Dao.salvarEEnviar(new RespostaQuestao(u, q1, null, "A", true));
        Dao.salvarEEnviar(new RespostaQuestao(u, q2, null, "B", false));
        Dao.salvarEEnviar(new RespostaQuestao(u, q2, null, "B", false));

        List<RespostaQuestaoRepository.AreaAgregado> porArea = RespostaQuestaoRepository.agregadoPorArea(u.getId());
        assertEquals(1, porArea.size());
        assertEquals(3L, porArea.get(0).getRespondidas().longValue());
        assertEquals(1L, porArea.get(0).getAcertos().longValue());

        assertEquals(2, RespostaQuestaoRepository.agregadoPorAssunto(u.getId()).size());
        assertEquals(1L, RespostaQuestaoRepository.questoesDistintasAcertadas(u.getId()));
        assertEquals(Arrays.asList(q2.getId()), RespostaQuestaoRepository.idsComUltimoErro(u.getId(), 10));
        assertEquals(3, RespostaQuestaoRepository.findByUsuarioIdAndRespondidaEmAfter(u.getId(),
                LocalDateTime.now().minusDays(1)).size());

        List<RespostaQuestaoRepository.UsoProjecao> uso =
                RespostaQuestaoRepository.usoDasQuestoes(u.getId(), Arrays.asList(q1.getId(), q2.getId()));
        assertEquals(2, uso.size());
        assertTrue(RespostaQuestaoRepository.usoDasQuestoes(u.getId(), java.util.Collections.<Long>emptyList()).isEmpty());
    }

    @Test
    public void simuladoGuardaAListaDeQuestoes() {
        Usuario u = novoUsuario();
        Questao q = novaQuestao("sim-" + unico());
        Simulado s = new Simulado(u, TipoSimulado.AREA, AreaEnem.MATEMATICA);
        s.getQuestoes().add(q.getId());
        s = Dao.salvarEEnviar(s);
        JPA.em().clear();
        Simulado lido = repositories.SimuladoRepository.findByIdAndUsuarioId(s.getId(), u.getId()).get();
        assertEquals(Arrays.asList(q.getId()), lido.getQuestoes());
        assertFalse(repositories.SimuladoRepository.findByIdAndUsuarioId(s.getId(), u.getId() + 999).isPresent());
    }
}
