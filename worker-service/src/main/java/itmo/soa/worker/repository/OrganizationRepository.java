package itmo.soa.worker.repository;

import itmo.soa.worker.entity.OrganizationEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.Optional;

@ApplicationScoped
public class OrganizationRepository {

    @PersistenceContext(unitName = "workerPU")
    private EntityManager em;

    public Optional<OrganizationEntity> findById(long id) {
        return Optional.ofNullable(em.find(OrganizationEntity.class, id));
    }

    public boolean existsById(long id) {
        return findById(id).isPresent();
    }

    public OrganizationEntity save(OrganizationEntity entity) {
        if (entity.getId() == null) {
            em.persist(entity);
            return entity;
        }
        return em.merge(entity);
    }
}
