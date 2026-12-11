import java.util.UUID;
import java.util.concurrent.Callable;

import api.NegocioException;
import models.AreaEnem;
import models.Dificuldade;
import models.Nivel;
import models.OrigemQuestao;
import models.Questao;
import models.PerfilEstudo;
import models.Usuario;
import play.db.jpa.JPA;
import repositories.CursoRepository;
import repositories.Dao;
import repositories.InstituicaoRepository;
import repositories.PerfilEstudoRepository;

/**
 * Dados de teste. Cada teste cria o seu próprio curso, instituição e usuário (com códigos únicos),
 * então não depende dos dados de exemplo das migrations e um teste não interfere no outro.
 */
public class Dados {

    public static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /** Cria um curso com os pesos dados (matemática, natureza, redação, linguagens, humanas) e devolve o código. */
    public static String novoCurso(final int mat, final int nat, final int red, final int lin, final int hum) {
        final String codigo = "c" + unico();
        Banco.transacao(() -> {
            JPA.em().createNativeQuery("insert into curso (codigo, nome, generico, pesos_estimados, peso_matematica,"
                    + " peso_natureza, peso_redacao, peso_linguagens, peso_humanas)"
                    + " values (?1, ?2, false, true, ?3, ?4, ?5, ?6, ?7)")
                    .setParameter(1, codigo).setParameter(2, "Curso " + codigo)
                    .setParameter(3, mat).setParameter(4, nat).setParameter(5, red)
                    .setParameter(6, lin).setParameter(7, hum).executeUpdate();
            return null;
        });
        return codigo;
    }

    /** Pesos do curso de Direito do protótipo: 2, 2, 5, 5, 5. */
    public static String cursoDireito() { return novoCurso(2, 2, 5, 5, 5); }

    /** Pesos do curso de Medicina do protótipo: 5, 5, 4, 3, 2. */
    public static String cursoMedicina() { return novoCurso(5, 5, 4, 3, 2); }

    public static String novaInstituicao() {
        final String sigla = "i" + unico();
        Banco.transacao(() -> {
            JPA.em().createNativeQuery("insert into instituicao (sigla, nome) values (?1, ?2)")
                    .setParameter(1, sigla).setParameter(2, "Instituição " + sigla).executeUpdate();
            return null;
        });
        return sigla;
    }

    public static String novoEmail() {
        return "u" + unico() + "@email.com";
    }

    /** Cria usuário + perfil (curso e instituição opcionais, nível intermediário) e devolve o e-mail. */
    public static String novoPerfil(final String curso, final String instituicao, final String modalidade,
                                    final Integer minutos) {
        final String email = novoEmail();
        Banco.transacao(() -> {
            Usuario usuario = Dao.salvarEEnviar(new Usuario("Ana", email, "hash"));
            PerfilEstudo perfil = new PerfilEstudo(usuario);
            if (curso != null) perfil.setCurso(CursoRepository.findByCodigo(curso).get());
            if (instituicao != null) perfil.setInstituicao(InstituicaoRepository.findBySigla(instituicao).get());
            perfil.setModalidadeIngresso(modalidade);
            perfil.setNivel(Nivel.INTERMEDIARIO);
            perfil.setMinutosDiarios(minutos);
            PerfilEstudoRepository.saveAndFlush(perfil);
            return null;
        });
        return email;
    }

    /** Status HTTP do NegocioException lançado por uma tarefa (falha o teste se nenhum for lançado). */
    public static int statusDoErro(Callable<?> tarefa) {
        try {
            Banco.transacao(tarefa);
        } catch (RuntimeException e) {
            Throwable t = e;
            while (t != null && !(t instanceof NegocioException)) {
                t = t.getCause();
            }
            if (t != null) {
                return ((NegocioException) t).getStatus();
            }
            throw e;
        }
        throw new AssertionError("esperava um NegocioException, mas nada foi lançado");
    }

    /** Cria uma questão ativa com alternativas A-D; "correta" é a letra do gabarito. Devolve o id. */
    public static Long novaQuestao(final AreaEnem area, final String assunto, final String correta) {
        return Banco.transacao(() -> {
            Questao q = new Questao(area, "Disciplina de teste", assunto, Dificuldade.MEDIO, null,
                    OrigemQuestao.AUTORAL, null, "Enunciado " + assunto, "Resolução " + assunto);
            for (String letra : new String[] {"A", "B", "C", "D"}) {
                q.adicionarAlternativa(letra, "Texto " + letra, letra.equals(correta));
            }
            return Dao.salvarEEnviar(q).getId();
        });
    }

    /** Desativa todas as questões existentes, para o teste controlar exatamente o que pode ser sorteado. */
    public static void isolarQuestoes() {
        Banco.transacao(() -> {
            JPA.em().createQuery("update Questao q set q.ativa = false").executeUpdate();
            return null;
        });
    }

    /** Uma letra de A a D que NÃO é o gabarito. */
    public static String letraErrada(String correta) {
        return "A".equals(correta) ? "B" : "A";
    }

    public static long respostasGravadas() {
        return Banco.transacao(() -> repositories.RespostaQuestaoRepository.countByCorretaTrue()
                + JPA.em().createQuery("select count(r) from RespostaQuestao r where r.correta = false", Long.class)
                        .getSingleResult());
    }
}
