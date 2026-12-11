package repositories;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import models.AreaEnem;
import models.RespostaQuestao;

public class RespostaQuestaoRepository {

    /** Quantas vezes e quando o estudante respondeu uma questão. */
    public static class UsoProjecao {
        private final Long questaoId;
        private final Long vezes;
        private final LocalDateTime ultima;

        public UsoProjecao(Long questaoId, Long vezes, LocalDateTime ultima) {
            this.questaoId = questaoId;
            this.vezes = vezes;
            this.ultima = ultima;
        }

        public Long getQuestaoId() { return questaoId; }
        public Long getVezes() { return vezes; }
        public LocalDateTime getUltima() { return ultima; }
    }

    public static class AreaAgregado {
        private final AreaEnem area;
        private final Long respondidas;
        private final Long acertos;

        public AreaAgregado(AreaEnem area, Long respondidas, Long acertos) {
            this.area = area;
            this.respondidas = respondidas;
            this.acertos = acertos;
        }

        public AreaEnem getArea() { return area; }
        public Long getRespondidas() { return respondidas; }
        public Long getAcertos() { return acertos; }
    }

    public static class AssuntoAgregado {
        private final AreaEnem area;
        private final String assunto;
        private final Long respondidas;
        private final Long acertos;

        public AssuntoAgregado(AreaEnem area, String assunto, Long respondidas, Long acertos) {
            this.area = area;
            this.assunto = assunto;
            this.respondidas = respondidas;
            this.acertos = acertos;
        }

        public AreaEnem getArea() { return area; }
        public String getAssunto() { return assunto; }
        public Long getRespondidas() { return respondidas; }
        public Long getAcertos() { return acertos; }
    }

    public static class InstanteResposta {
        private final LocalDateTime respondidaEm;
        private final boolean correta;

        public InstanteResposta(LocalDateTime respondidaEm, boolean correta) {
            this.respondidaEm = respondidaEm;
            this.correta = correta;
        }

        public LocalDateTime getRespondidaEm() { return respondidaEm; }
        public boolean getCorreta() { return correta; }
    }

    public static List<AreaAgregado> agregadoPorArea(Long usuarioId) {
        List<Object[]> linhas = Dao.em().createQuery("select r.questao.area, count(r),"
                + " sum(case when r.correta = true then 1 else 0 end)"
                + " from RespostaQuestao r where r.usuario.id = :usuarioId group by r.questao.area", Object[].class)
                .setParameter("usuarioId", usuarioId).getResultList();
        List<AreaAgregado> saida = new ArrayList<AreaAgregado>();
        for (Object[] l : linhas) {
            saida.add(new AreaAgregado((AreaEnem) l[0], (Long) l[1], (Long) l[2]));
        }
        return saida;
    }

    public static List<AssuntoAgregado> agregadoPorAssunto(Long usuarioId) {
        List<Object[]> linhas = Dao.em().createQuery("select r.questao.area, r.questao.assunto, count(r),"
                + " sum(case when r.correta = true then 1 else 0 end)"
                + " from RespostaQuestao r where r.usuario.id = :usuarioId"
                + " group by r.questao.area, r.questao.assunto", Object[].class)
                .setParameter("usuarioId", usuarioId).getResultList();
        List<AssuntoAgregado> saida = new ArrayList<AssuntoAgregado>();
        for (Object[] l : linhas) {
            saida.add(new AssuntoAgregado((AreaEnem) l[0], (String) l[1], (Long) l[2], (Long) l[3]));
        }
        return saida;
    }

    public static List<InstanteResposta> findByUsuarioIdAndRespondidaEmAfter(Long usuarioId, LocalDateTime desde) {
        List<Object[]> linhas = Dao.em().createQuery("select r.respondidaEm, r.correta from RespostaQuestao r"
                + " where r.usuario.id = :usuarioId and r.respondidaEm > :desde", Object[].class)
                .setParameter("usuarioId", usuarioId).setParameter("desde", desde).getResultList();
        List<InstanteResposta> saida = new ArrayList<InstanteResposta>();
        for (Object[] l : linhas) {
            saida.add(new InstanteResposta((LocalDateTime) l[0], ((Boolean) l[1]).booleanValue()));
        }
        return saida;
    }

    /** Quantas vezes e quando o estudante respondeu cada questão (só as que já respondeu). */
    public static List<UsoProjecao> usoDasQuestoes(Long usuarioId, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList(); // "in ()" vazio dá erro de SQL
        }
        List<Object[]> linhas = Dao.em().createQuery("select r.questao.id, count(r), max(r.respondidaEm)"
                + " from RespostaQuestao r where r.usuario.id = :usuarioId and r.questao.id in :ids"
                + " group by r.questao.id", Object[].class)
                .setParameter("usuarioId", usuarioId).setParameter("ids", ids).getResultList();
        List<UsoProjecao> saida = new ArrayList<UsoProjecao>();
        for (Object[] l : linhas) {
            saida.add(new UsoProjecao((Long) l[0], (Long) l[1], (LocalDateTime) l[2]));
        }
        return saida;
    }

    /** Questões cuja resposta mais recente do estudante foi errada, da mais nova para a mais antiga. */
    public static List<Long> idsComUltimoErro(Long usuarioId, int limite) {
        return Dao.em().createQuery("select r.questao.id from RespostaQuestao r"
                + " where r.usuario.id = :usuarioId and r.correta = false"
                + " and r.id = (select max(r2.id) from RespostaQuestao r2"
                + "             where r2.usuario.id = :usuarioId and r2.questao.id = r.questao.id)"
                + " order by r.id desc", Long.class)
                .setParameter("usuarioId", usuarioId).setMaxResults(limite).getResultList();
    }

    /** Quantas questões diferentes o estudante já acertou ao menos uma vez (base do XP). */
    public static long questoesDistintasAcertadas(Long usuarioId) {
        return Dao.em().createQuery("select count(distinct r.questao.id) from RespostaQuestao r"
                + " where r.usuario.id = :usuarioId and r.correta = true", Long.class)
                .setParameter("usuarioId", usuarioId).getSingleResult();
    }

    public static long countByCorretaTrue() {
        return Dao.em().createQuery("select count(r) from RespostaQuestao r where r.correta = true", Long.class)
                .getSingleResult();
    }

    /** Estudantes diferentes que responderam ao menos uma questão desde a data (só a contagem). */
    public static long estudantesAtivosDesde(LocalDateTime desde) {
        return Dao.em().createQuery("select count(distinct r.usuario.id) from RespostaQuestao r"
                + " where r.respondidaEm >= :desde", Long.class).setParameter("desde", desde).getSingleResult();
    }

    public static Optional<RespostaQuestao> findFirstByUsuarioIdAndQuestaoIdOrderByIdDesc(Long usuarioId, Long questaoId) {
        return Dao.primeiro(Dao.em().createQuery("select r from RespostaQuestao r where r.usuario.id = :uid"
                + " and r.questao.id = :qid order by r.id desc", RespostaQuestao.class)
                .setParameter("uid", usuarioId).setParameter("qid", questaoId));
    }

    public static List<RespostaQuestao> findByUsuarioIdOrderByIdDesc(Long usuarioId, int limite) {
        return Dao.em().createQuery("select r from RespostaQuestao r where r.usuario.id = :uid order by r.id desc",
                RespostaQuestao.class).setParameter("uid", usuarioId).setMaxResults(limite).getResultList();
    }

    public static List<RespostaQuestao> findBySimuladoId(Long simuladoId) {
        return Dao.em().createQuery("select r from RespostaQuestao r where r.simulado.id = :sid", RespostaQuestao.class)
                .setParameter("sid", simuladoId).getResultList();
    }

    public static boolean existsBySimuladoIdAndQuestaoId(Long simuladoId, Long questaoId) {
        return Dao.existe(Dao.em().createQuery("select count(r) from RespostaQuestao r"
                + " where r.simulado.id = :sid and r.questao.id = :qid", Long.class)
                .setParameter("sid", simuladoId).setParameter("qid", questaoId));
    }

    public static long count() { return Dao.contar(RespostaQuestao.class); }
    public static RespostaQuestao save(RespostaQuestao resposta) { return Dao.salvar(resposta); }
    public static RespostaQuestao saveAndFlush(RespostaQuestao resposta) { return Dao.salvarEEnviar(resposta); }
}
