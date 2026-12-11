package repositories;

import java.util.List;
import java.util.Optional;

import models.Simulado;

public class SimuladoRepository {

    public static long countByFinalizadoEmIsNotNull() {
        return Dao.em().createQuery("select count(s) from Simulado s where s.finalizadoEm is not null", Long.class)
                .getSingleResult();
    }

    /** O estudante tem um simulado ainda não finalizado que contém esta questão? */
    public static boolean existeAbertoComQuestao(Long usuarioId, Long questaoId) {
        Long total = Dao.em().createQuery("select count(s) from Simulado s join s.questoes q"
                + " where s.usuario.id = :uid and s.finalizadoEm is null and q = :qid", Long.class)
                .setParameter("uid", usuarioId).setParameter("qid", questaoId).getSingleResult();
        return total > 0;
    }

    public static Optional<Simulado> findByIdAndUsuarioId(Long id, Long usuarioId) {
        return Dao.primeiro(Dao.em().createQuery("select s from Simulado s where s.id = :id and s.usuario.id = :uid", Simulado.class)
                .setParameter("id", id).setParameter("uid", usuarioId));
    }

    public static List<Simulado> findTop20ByUsuarioIdOrderByIdDesc(Long usuarioId) {
        return Dao.em().createQuery("select s from Simulado s where s.usuario.id = :id order by s.id desc", Simulado.class)
                .setParameter("id", usuarioId).setMaxResults(20).getResultList();
    }

    public static Optional<Simulado> findById(Long id) { return Dao.porId(Simulado.class, id); }
    public static Simulado save(Simulado simulado) { return Dao.salvar(simulado); }
    public static Simulado saveAndFlush(Simulado simulado) { return Dao.salvarEEnviar(simulado); }
}
