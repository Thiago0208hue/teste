import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import api.RecomendacaoResponse;
import calculos.DesempenhoArea;
import calculos.NivelPrioridade;
import calculos.OrigemPeso;
import calculos.PrioridadeArea;
import models.AreaEnem;
import models.Curso;
import models.Instituicao;
import models.NotaCorte;
import models.PerfilEstudo;
import models.PesoInstituicao;
import repositories.CursoRepository;
import repositories.Dao;
import repositories.InstituicaoRepository;
import repositories.PerfilEstudoRepository;
import services.PersonalizacaoService;

/** Portado do PersonalizacaoServiceTest do Spring (cada teste cria seu curso, instituição e usuário). */
public class PersonalizacaoServiceTest extends Util {

    private static final String AMPLA = "Ampla concorrência";

    private static PrioridadeArea da(RecomendacaoResponse r, String area) {
        for (PrioridadeArea p : r.prioridades()) {
            if (p.area().equals(area)) return p;
        }
        throw new AssertionError("área não encontrada: " + area);
    }

    private static RecomendacaoResponse recomendar(final String email, final Map<String, DesempenhoArea> desempenho) {
        return Banco.transacao(() -> PersonalizacaoService.recomendar(email, desempenho));
    }

    @Test
    public void direitoPriorizaRedacaoLinguagensEHumanas() {
        String email = Dados.novoPerfil(Dados.cursoDireito(), Dados.novaInstituicao(), AMPLA, 120);

        RecomendacaoResponse r = recomendar(email, null);

        assertEquals(5, r.prioridades().size());
        assertEquals(NivelPrioridade.ALTA, da(r, "redacao").nivel());
        assertEquals(NivelPrioridade.ALTA, da(r, "humanas").nivel());
        assertEquals(NivelPrioridade.BAIXA, da(r, "matematica").nivel());
        assertEquals(OrigemPeso.CURSO_ESTIMADO, da(r, "redacao").origemPeso());
        assertTrue(contemAviso(r, "estimativa do Nivora"));
    }

    @Test
    public void pesoCadastradoDaInstituicaoMudaARecomendacao() {
        final String curso = Dados.cursoMedicina();
        final String inst = Dados.novaInstituicao();
        String email = Dados.novoPerfil(curso, inst, AMPLA, 120);

        assertEquals(NivelPrioridade.ALTA, da(recomendar(email, null), "natureza").nivel());

        Banco.transacao(() -> Dao.salvarEEnviar(new PesoInstituicao(CursoRepository.findByCodigo(curso).get(),
                InstituicaoRepository.findBySigla(inst).get(), AreaEnem.NATUREZA,
                new BigDecimal("2.00"), 2025, "Dado de teste, não oficial", true)));
        RecomendacaoResponse r = recomendar(email, null);

        PrioridadeArea natureza = da(r, "natureza");
        assertEquals(2.0, natureza.peso());
        assertEquals(NivelPrioridade.BAIXA, natureza.nivel());
        assertEquals(OrigemPeso.INSTITUICAO_ESTIMADO, natureza.origemPeso());
        assertTrue(natureza.motivos().get(0).contains("Dado de teste"));
        assertEquals(OrigemPeso.CURSO_ESTIMADO, da(r, "matematica").origemPeso());
    }

    @Test
    public void usaOPesoDoAnoMaisRecente() {
        final String curso = Dados.cursoMedicina();
        final String inst = Dados.novaInstituicao();
        String email = Dados.novoPerfil(curso, inst, AMPLA, 120);
        Banco.transacao(() -> {
            Curso c = CursoRepository.findByCodigo(curso).get();
            Instituicao i = InstituicaoRepository.findBySigla(inst).get();
            Dao.salvar(new PesoInstituicao(c, i, AreaEnem.NATUREZA, new BigDecimal("1.00"), 2023, "Teste 2023", true));
            Dao.salvarEEnviar(new PesoInstituicao(c, i, AreaEnem.NATUREZA, new BigDecimal("4.00"), 2025, "Teste 2025", true));
            return null;
        });

        assertEquals(4.0, da(recomendar(email, null), "natureza").peso());
    }

    private static void notaDeCorte(final String curso, final String inst, final String modalidade, final int ano,
                                    final String nota, final String fonte) {
        Banco.transacao(() -> Dao.salvarEEnviar(new NotaCorte(CursoRepository.findByCodigo(curso).get(),
                InstituicaoRepository.findBySigla(inst).get(), modalidade, ano, new BigDecimal(nota), fonte, true)));
    }

    @Test
    public void notaDeCorteDaModalidadeEscolhidaEhUsadaComAnoEFonte() {
        String curso = Dados.cursoDireito();
        String inst = Dados.novaInstituicao();
        String email = Dados.novoPerfil(curso, inst, AMPLA, 120);
        notaDeCorte(curso, inst, AMPLA, 2024, "650.00", "Teste 2024");
        notaDeCorte(curso, inst, AMPLA, 2025, "720.00", "Teste 2025");

        RecomendacaoResponse r = recomendar(email, null);

        assertNotNull(r.notaCorte());
        assertEquals(2025, r.notaCorte().ano().intValue());
        assertEquals("Teste 2025", r.notaCorte().fonte());
        // Sem nota desejada, a nota de corte (720) vira a nota-alvo e reforça áreas de peso alto
        assertEquals(5.5, da(r, "redacao").score());
        assertTrue(contemAviso(r, "Nota de corte de referência"));
    }

    @Test
    public void notaDesejadaAbaixoDoCorteGeraAviso() {
        final String curso = Dados.cursoDireito();
        String inst = Dados.novaInstituicao();
        final String email = Dados.novoPerfil(curso, inst, AMPLA, 120);
        Banco.transacao(() -> {
            PerfilEstudoRepository.findByUsuarioEmail(email).get().setNotaPretendida(new BigDecimal("600"));
            return null;
        });
        notaDeCorte(curso, inst, AMPLA, 2025, "720.00", "Teste");

        RecomendacaoResponse r = recomendar(email, null);

        assertTrue(contemAviso(r, "abaixo da nota de corte"));
        assertEquals(5.0, da(r, "redacao").score());
    }

    @Test
    public void semNotaDeCorteParaAModalidadeNaoInventaNada() {
        String curso = Dados.cursoDireito();
        String inst = Dados.novaInstituicao();
        String email = Dados.novoPerfil(curso, inst, "Escola pública", 120);
        notaDeCorte(curso, inst, AMPLA, 2025, "720.00", "Teste");

        RecomendacaoResponse r = recomendar(email, null);

        assertNull(r.notaCorte());
        assertTrue(contemAviso(r, "Não há nota de corte"));
    }

    @Test
    public void funcionaSemInstituicaoEscolhida() {
        String email = Dados.novoPerfil(Dados.cursoDireito(), null, null, 120);

        RecomendacaoResponse r = recomendar(email, null);

        assertEquals(5, r.prioridades().size());
        assertNull(r.notaCorte());
        assertTrue(contemAviso(r, "Nenhuma instituição"));
    }

    @Test
    public void dificuldadesEDesempenhoEntramNoCalculo() {
        final String email = Dados.novoPerfil(Dados.cursoDireito(), Dados.novaInstituicao(), AMPLA, 120);
        Banco.transacao(() -> {
            PerfilEstudoRepository.findByUsuarioEmail(email).get().getDificuldades()
                    .addAll(Arrays.asList("Matemática", "Física"));
            return null;
        });
        Map<String, DesempenhoArea> desempenho = new HashMap<String, DesempenhoArea>();
        desempenho.put("matematica", new DesempenhoArea(10, 3));

        RecomendacaoResponse r = recomendar(email, desempenho);

        // peso 2 + dificuldade 2 + desempenho baixo 2
        assertEquals(6.0, da(r, "matematica").score());
        assertEquals(NivelPrioridade.ALTA, da(r, "matematica").nivel());
        // peso 2 + dificuldade 2 (Física pertence a Natureza)
        assertEquals(4.0, da(r, "natureza").score());
    }

    @Test
    public void perfilSemCursoExigeOnboarding() {
        final String email = Dados.novoPerfil(null, null, null, 120);
        assertEquals(409, Dados.statusDoErro(() -> PersonalizacaoService.recomendar(email, null)));
    }

    @Test
    public void desempenhoInvalidoEhRejeitado() {
        final String email = Dados.novoPerfil(Dados.cursoDireito(), Dados.novaInstituicao(), AMPLA, 120);
        final Map<String, DesempenhoArea> acertosDemais = Collections.singletonMap("matematica", new DesempenhoArea(5, 9));
        final Map<String, DesempenhoArea> areaDesconhecida = Collections.singletonMap("geografia", new DesempenhoArea(5, 1));
        assertEquals(400, Dados.statusDoErro(() -> PersonalizacaoService.recomendar(email, acertosDemais)));
        assertEquals(400, Dados.statusDoErro(() -> PersonalizacaoService.recomendar(email, areaDesconhecida)));
    }

    @Test
    public void perfilInexistenteRetorna404() {
        assertEquals(404, Dados.statusDoErro(() -> PersonalizacaoService.recomendar("nao-existe@email.com", null)));
    }

    private static boolean contemAviso(RecomendacaoResponse r, String trecho) {
        for (String a : r.avisos()) {
            if (a.contains(trecho)) return true;
        }
        return false;
    }
}
