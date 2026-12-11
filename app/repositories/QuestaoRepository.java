package repositories;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.persistence.TypedQuery;

import models.AreaEnem;
import models.CatalogoItem;
import models.Dificuldade;
import models.Questao;

public class QuestaoRepository {

    /**
     * IDs das questões ativas que atendem aos filtros (filtro nulo = qualquer valor).
     * A consulta é montada só com os filtros informados, para não depender de "parâmetro is null".
     */
    public static List<Long> idsAtivos(AreaEnem area, String disciplina, String assunto, Integer ano,
                                       Dificuldade dificuldade) {
        StringBuilder jpql = new StringBuilder("select q.id from Questao q where q.ativa = true");
        List<Object[]> parametros = new ArrayList<Object[]>();
        if (area != null) { jpql.append(" and q.area = :area"); parametros.add(new Object[] {"area", area}); }
        if (disciplina != null) { jpql.append(" and q.disciplina = :disciplina"); parametros.add(new Object[] {"disciplina", disciplina}); }
        if (assunto != null) { jpql.append(" and q.assunto = :assunto"); parametros.add(new Object[] {"assunto", assunto}); }
        if (ano != null) { jpql.append(" and q.ano = :ano"); parametros.add(new Object[] {"ano", ano}); }
        if (dificuldade != null) { jpql.append(" and q.dificuldade = :dificuldade"); parametros.add(new Object[] {"dificuldade", dificuldade}); }
        TypedQuery<Long> consulta = Dao.em().createQuery(jpql.toString(), Long.class);
        for (Object[] p : parametros) {
            consulta.setParameter((String) p[0], p[1]);
        }
        return consulta.getResultList();
    }

    /** Combinações existentes de área, disciplina, assunto e ano, com a quantidade de questões. */
    public static List<CatalogoItem> catalogo() {
        return Dao.em().createQuery("select new models.CatalogoItem(q.area, q.disciplina, q.assunto, q.ano, count(q))"
                + " from Questao q where q.ativa = true"
                + " group by q.area, q.disciplina, q.assunto, q.ano"
                + " order by q.area, q.disciplina, q.assunto", CatalogoItem.class).getResultList();
    }

    public static Optional<Questao> findById(Long id) { return Dao.porId(Questao.class, id); }
    public static List<Questao> findAll() { return Dao.todos(Questao.class); }
    public static long count() { return Dao.contar(Questao.class); }
    public static Questao save(Questao questao) { return Dao.salvar(questao); }
    public static Questao saveAndFlush(Questao questao) { return Dao.salvarEEnviar(questao); }
}
