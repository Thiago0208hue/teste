package repositories;

import java.util.List;

import models.PesoInstituicao;

public class PesoInstituicaoRepository {

    public static List<PesoInstituicao> findByCursoIdAndInstituicaoId(Long cursoId, Long instituicaoId) {
        return Dao.em().createQuery("select p from PesoInstituicao p where p.curso.id = :curso"
                + " and p.instituicao.id = :inst", PesoInstituicao.class)
                .setParameter("curso", cursoId).setParameter("inst", instituicaoId).getResultList();
    }

    public static PesoInstituicao saveAndFlush(PesoInstituicao peso) { return Dao.salvarEEnviar(peso); }
    public static PesoInstituicao save(PesoInstituicao peso) { return Dao.salvar(peso); }
}
