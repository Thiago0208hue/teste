package repositories;

import java.util.Optional;

import models.Usuario;

public class UsuarioRepository {

    public static Optional<Usuario> findByEmail(String email) {
        return Dao.primeiro(Dao.em().createQuery("select u from Usuario u where u.email = :email", Usuario.class)
                .setParameter("email", email));
    }

    public static boolean existsByEmail(String email) {
        return Dao.existe(Dao.em().createQuery("select count(u) from Usuario u where u.email = :email", Long.class)
                .setParameter("email", email));
    }

    public static Optional<Usuario> findById(Long id) { return Dao.porId(Usuario.class, id); }
    public static Usuario save(Usuario usuario) { return Dao.salvar(usuario); }
    public static Usuario saveAndFlush(Usuario usuario) { return Dao.salvarEEnviar(usuario); }
    public static long count() { return Dao.contar(Usuario.class); }
}
