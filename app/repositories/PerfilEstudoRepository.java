package repositories;

import java.util.Optional;

import models.PerfilEstudo;

public class PerfilEstudoRepository {

    public static long countByOnboardingConcluidoTrue() {
        return Dao.em().createQuery("select count(p) from PerfilEstudo p where p.onboardingConcluido = true", Long.class)
                .getSingleResult();
    }

    public static Optional<PerfilEstudo> findByUsuarioId(Long usuarioId) {
        return Dao.primeiro(Dao.em().createQuery("select p from PerfilEstudo p where p.usuario.id = :id", PerfilEstudo.class)
                .setParameter("id", usuarioId));
    }

    public static Optional<PerfilEstudo> findByUsuarioEmail(String email) {
        return Dao.primeiro(Dao.em().createQuery("select p from PerfilEstudo p where p.usuario.email = :email", PerfilEstudo.class)
                .setParameter("email", email));
    }

    public static PerfilEstudo save(PerfilEstudo perfil) { return Dao.salvar(perfil); }
    public static PerfilEstudo saveAndFlush(PerfilEstudo perfil) { return Dao.salvarEEnviar(perfil); }
}
