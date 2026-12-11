package repositories;

import java.util.List;
import java.util.Optional;

import models.TemaRedacao;

public class TemaRedacaoRepository {

    public static List<TemaRedacao> findByAtivoTrueOrderById() {
        return Dao.em().createQuery("select t from TemaRedacao t where t.ativo = true order by t.id", TemaRedacao.class)
                .getResultList();
    }

    public static Optional<TemaRedacao> findById(Long id) { return Dao.porId(TemaRedacao.class, id); }
    public static long count() { return Dao.contar(TemaRedacao.class); }
}
