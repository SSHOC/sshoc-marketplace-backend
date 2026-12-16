package eu.sshopencloud.marketplace.repositories.collections;

import eu.sshopencloud.marketplace.model.collections.CollectionContributor;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import java.util.List;

@Repository
public class CollectionContributorCriteriaRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public boolean existsByActorId(Long actorId) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<CollectionContributor> rootCollectionContributor = cq.from(CollectionContributor.class);
        cq.select(cb.count(rootCollectionContributor));
        cq.where(cb.equal(rootCollectionContributor.get("actor").get("id"), actorId));
        TypedQuery<Long> query = entityManager.createQuery(cq);
        return query.getSingleResult() > 0;
    }

    public List<CollectionContributor> findByActorId(Long actorId) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<CollectionContributor> cq = cb.createQuery(CollectionContributor.class);
        Root<CollectionContributor> rootCollectionContributor = cq.from(CollectionContributor.class);
        cq.select(rootCollectionContributor);
        cq.where(cb.equal(rootCollectionContributor.get("actor").get("id"), actorId));
        TypedQuery<CollectionContributor> query = entityManager.createQuery(cq);
        return query.getResultList();
    }

    public int deleteByActorId(Long actorId) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaDelete<CollectionContributor> criteriaDelete = cb.createCriteriaDelete(CollectionContributor.class);
        Root<CollectionContributor> rootCollectionContributor = criteriaDelete.from(CollectionContributor.class);
        criteriaDelete.where(
                cb.and(
                        cb.equal(rootCollectionContributor.get("actor").get("id"), actorId)
                )
        );
        Query query = entityManager.createQuery(criteriaDelete);
        return query.executeUpdate();
    }
}
