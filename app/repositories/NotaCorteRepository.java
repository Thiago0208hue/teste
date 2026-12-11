package repositories;

import java.util.List;

import models.NotaCorte;

public class NotaCorteRepository {

    public static List<NotaCorte> findByCursoIdAndInstituicaoIdOrderByAnoDesc(Long cursoId, Long instituicaoId) {
        return Dao.em().createQuery("select n from NotaCorte n where n.curso.id = :curso and n.instituicao.id = :inst"
                + " order by n.ano desc", NotaCorte.class)
                .setParameter("curso", cursoId).setParameter("inst", instituicaoId).getResultList();
    }

    public static NotaCorte saveAndFlush(NotaCorte nota) { return Dao.salvarEEnviar(nota); }
    public static NotaCorte save(NotaCorte nota) { return Dao.salvar(nota); }
}
