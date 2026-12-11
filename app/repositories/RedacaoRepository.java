package repositories;

import java.util.List;
import java.util.Optional;

import models.Redacao;

public class RedacaoRepository {

    public static List<Redacao> findTop20ByUsuarioIdOrderByIdDesc(Long usuarioId) {
        return Dao.em().createQuery("select r from Redacao r where r.usuario.id = :id order by r.id desc", Redacao.class)
                .setParameter("id", usuarioId).setMaxResults(20).getResultList();
    }

    public static Optional<Redacao> findByIdAndUsuarioId(Long id, Long usuarioId) {
        return Dao.primeiro(Dao.em().createQuery("select r from Redacao r where r.id = :id and r.usuario.id = :uid", Redacao.class)
                .setParameter("id", id).setParameter("uid", usuarioId));
    }

    public static long countByUsuarioId(Long usuarioId) {
        return Dao.em().createQuery("select count(r) from Redacao r where r.usuario.id = :id", Long.class)
                .setParameter("id", usuarioId).getSingleResult();
    }

    public static long count() { return Dao.contar(Redacao.class); }
    public static Redacao save(Redacao redacao) { return Dao.salvar(redacao); }
    public static Redacao saveAndFlush(Redacao redacao) { return Dao.salvarEEnviar(redacao); }
}
