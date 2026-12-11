package repositories;

import java.util.List;
import java.util.Optional;

import models.Instituicao;

public class InstituicaoRepository {

    public static Optional<Instituicao> findBySigla(String sigla) {
        return Dao.primeiro(Dao.em().createQuery("select i from Instituicao i where i.sigla = :sigla", Instituicao.class)
                .setParameter("sigla", sigla));
    }

    public static Optional<Instituicao> findById(Long id) { return Dao.porId(Instituicao.class, id); }
    public static List<Instituicao> findAll() { return Dao.todos(Instituicao.class); }
    public static long count() { return Dao.contar(Instituicao.class); }
}
