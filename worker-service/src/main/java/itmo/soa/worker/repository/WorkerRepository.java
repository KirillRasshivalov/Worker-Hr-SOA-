package itmo.soa.worker.repository;

import itmo.soa.worker.entity.WorkerEntity;
import itmo.soa.worker.exception.BadRequestException;
import itmo.soa.workerhr.model.Person;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class WorkerRepository {

    @PersistenceContext(unitName = "workerPU")
    private EntityManager em;

    public Optional<WorkerEntity> findById(long id) {
        return Optional.ofNullable(em.find(WorkerEntity.class, id));
    }

    public boolean existsById(long id) {
        return findById(id).isPresent();
    }

    public WorkerEntity save(WorkerEntity entity) {
        if (entity.getId() == null) {
            em.persist(entity);
            em.flush();
            return entity;
        }
        return em.merge(entity);
    }

    public void delete(WorkerEntity entity) {
        WorkerEntity managed = entity;
        if (!em.contains(entity)) {
            managed = em.merge(entity);
        }
        em.remove(managed);
    }

    public void deleteAll(List<WorkerEntity> entities) {
        for (WorkerEntity entity : entities) {
            delete(entity);
        }
    }

    public WorkerPageResult findPage(Map<String, String> filters, int page, int size, String sort, String order) {
        if (page < 0) {
            throw new BadRequestException(
                    "Некорректный параметр запроса",
                    "page",
                    "Параметр 'page' должен быть >= 0"
            );
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException(
                    "Некорректный параметр запроса",
                    "size",
                    "Параметр 'size' должен быть в диапазоне 1..100"
            );
        }

        CriteriaBuilder cb = em.getCriteriaBuilder();

        CriteriaQuery<WorkerEntity> cq = cb.createQuery(WorkerEntity.class);
        Root<WorkerEntity> root = cq.from(WorkerEntity.class);
        Predicate predicate = WorkerCriteria.fromFilters(root, cb, filters);
        cq.where(predicate);
        cq.orderBy(WorkerCriteria.toOrder(root, cb, sort, order));

        TypedQuery<WorkerEntity> query = em.createQuery(cq);
        query.setFirstResult(page * size);
        query.setMaxResults(size);
        List<WorkerEntity> items = query.getResultList();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<WorkerEntity> countRoot = countQuery.from(WorkerEntity.class);
        countQuery.select(cb.count(countRoot));
        countQuery.where(WorkerCriteria.fromFilters(countRoot, cb, filters));
        long totalElements = em.createQuery(countQuery).getSingleResult();
        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);

        return new WorkerPageResult(items, page, size, totalElements, totalPages);
    }

    public Optional<WorkerEntity> findFirstBySalary(float salary) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<WorkerEntity> cq = cb.createQuery(WorkerEntity.class);
        Root<WorkerEntity> root = cq.from(WorkerEntity.class);
        cq.where(cb.equal(root.get("salary"), salary));
        cq.orderBy(cb.asc(root.get("id")));

        List<WorkerEntity> result = em.createQuery(cq)
                .setMaxResults(1)
                .getResultList();
        return result.stream().findFirst();
    }

    public List<WorkerEntity> findAllByPersonEquivalent(Person person) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<WorkerEntity> cq = cb.createQuery(WorkerEntity.class);
        Root<WorkerEntity> root = cq.from(WorkerEntity.class);
        cq.where(WorkerCriteria.personEquivalent(root, cb, person));
        return em.createQuery(cq).getResultList();
    }

    public double averageSalary() {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Double> cq = cb.createQuery(Double.class);
        Root<WorkerEntity> root = cq.from(WorkerEntity.class);
        cq.select(cb.avg(root.get("salary")));
        Double avg = em.createQuery(cq).getSingleResult();
        return avg == null ? 0.0 : avg;
    }
}
