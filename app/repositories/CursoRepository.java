package repositories;

import java.util.List;
import java.util.Optional;

import models.Curso;

public class CursoRepository {

    public static Optional<Curso> findByCodigo(String codigo) {
        return Dao.primeiro(Dao.em().createQuery("select c from Curso c where c.codigo = :codigo", Curso.class)
                .setParameter("codigo", codigo));
    }

    public static Optional<Curso> findById(Long id) { return Dao.porId(Curso.class, id); }
    public static List<Curso> findAll() { return Dao.todos(Curso.class); }
    public static long count() { return Dao.contar(Curso.class); }
}
