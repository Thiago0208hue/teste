package repositories;

import java.util.List;
import java.util.Optional;

import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;

import play.db.jpa.JPA;

/**
 * Operações comuns de acesso a dados (o que o JpaRepository do Spring fazia). Usa o EntityManager
 * da requisição do Play: cada ação roda dentro de uma transação aberta pelo próprio Play.
 */
public class Dao {

    public static EntityManager em() {
        return JPA.em();
    }

    /** Insere se ainda não tem id, senão atualiza (merge). Devolve a instância gerenciada. */
    public static <T> T salvar(T entidade) {
        EntityManager em = em();
        Object id = em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entidade);
        if (id == null) {
            em.persist(entidade);
            return entidade;
        }
        return em.merge(entidade);
    }

    /** Como salvar, mas já envia o SQL ao banco (violações de unicidade aparecem aqui). */
    public static <T> T salvarEEnviar(T entidade) {
        T salva = salvar(entidade);
        em().flush();
        return salva;
    }

    public static <T> Optional<T> porId(Class<T> tipo, Long id) {
        return Optional.ofNullable(em().find(tipo, id));
    }

    public static <T> List<T> todos(Class<T> tipo) {
        return em().createQuery("select e from " + tipo.getSimpleName() + " e", tipo).getResultList();
    }

    public static long contar(Class<?> tipo) {
        return em().createQuery("select count(e) from " + tipo.getSimpleName() + " e", Long.class).getSingleResult();
    }

    public static void apagar(Object entidade) {
        EntityManager em = em();
        em.remove(em.contains(entidade) ? entidade : em.merge(entidade));
    }

    public static <T> Optional<T> primeiro(TypedQuery<T> consulta) {
        List<T> lista = consulta.setMaxResults(1).getResultList();
        return lista.isEmpty() ? Optional.<T>empty() : Optional.of(lista.get(0));
    }

    public static boolean existe(TypedQuery<Long> contagem) {
        return contagem.getSingleResult() > 0;
    }
}
