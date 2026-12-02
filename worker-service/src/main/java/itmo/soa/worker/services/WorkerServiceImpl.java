package itmo.soa.worker.services;

import itmo.soa.worker.entity.OrganizationEntity;
import itmo.soa.worker.entity.WorkerEntity;
import itmo.soa.worker.exception.BadRequestException;
import itmo.soa.worker.exception.EmptyResultException;
import itmo.soa.worker.mapper.WorkerMapper;
import itmo.soa.worker.repository.OrganizationRepository;
import itmo.soa.worker.repository.WorkerRepository;
import itmo.soa.workerhr.ejb.WorkerBusinessRemote;
import itmo.soa.workerhr.model.CoordinatesPatch;
import itmo.soa.workerhr.model.Person;
import itmo.soa.workerhr.model.Worker;
import itmo.soa.workerhr.model.WorkerPage;
import jakarta.ejb.Remote;
import jakarta.ejb.Remove;
import jakarta.ejb.Stateful;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Stateful(name = "WorkerBusinessBean")
@Remote(WorkerBusinessRemote.class)
@TransactionAttribute(TransactionAttributeType.REQUIRED)
@Slf4j
public class WorkerServiceImpl implements WorkerService, WorkerBusinessRemote {

    private WorkerMapper workerMapper;
    private WorkerRepository workerRepository;
    private OrganizationRepository organizationRepository;

    public WorkerServiceImpl() {
    }

    @Inject
    public WorkerServiceImpl(
            WorkerMapper workerMapper,
            WorkerRepository workerRepository,
            OrganizationRepository organizationRepository
    ) {
        this.workerMapper = workerMapper;
        this.workerRepository = workerRepository;
        this.organizationRepository = organizationRepository;
    }

    @Override
    public Worker addNewWorker(Worker worker) {
        log.debug("Пришел запрос на сервис добавления нового работника: {}", worker);
        WorkerEntity workerEntity = workerMapper.toEntity(worker);
        applyOrganization(workerEntity, worker.getOrganizationId());
        workerRepository.save(workerEntity);
        return workerMapper.toDto(workerEntity);
    }

    @Override
    public Worker getWorkerById(long id) {
        log.debug("Пришел запрос на сервис получения работника по id: {}", id);
        requirePositiveId(id);
        WorkerEntity workerEntity = workerRepository.findById(id)
                .orElseThrow(() -> new EmptyResultException("Работник с id " + id + " не найден"));
        return workerMapper.toDto(workerEntity);
    }

    @Override
    public Worker updateWorker(long id, Worker worker) {
        log.debug("Пришел запрос на сервис обновления работника по id: {}, новые данные: {}", id, worker);
        requirePositiveId(id);
        WorkerEntity existingWorker = workerRepository.findById(id)
                .orElseThrow(() -> new EmptyResultException("Работник с id " + id + " не найден"));
        workerMapper.updateEntity(existingWorker, worker);
        applyOrganization(existingWorker, worker.getOrganizationId());
        return workerMapper.toDto(existingWorker);
    }

    @Override
    public Worker patchCoordinates(long id, CoordinatesPatch coordinates) {
        log.debug("Пришел запрос на сервис обновления координат работника по id: {}, новые координаты: {}",
                id, coordinates);
        requirePositiveId(id);
        if (coordinates == null || (coordinates.getX() == null && coordinates.getY() == null)) {
            throw new BadRequestException(
                    "Некорректное тело запроса",
                    "coordinates",
                    "Нужно указать хотя бы одно из полей x или y"
            );
        }
        WorkerEntity existingWorker = workerRepository.findById(id)
                .orElseThrow(() -> new EmptyResultException("Работник с id " + id + " не найден"));
        workerMapper.updateCoordinates(existingWorker, coordinates);
        return workerMapper.toDto(existingWorker);
    }

    @Override
    public void deleteWorker(long id) {
        log.debug("Пришел запрос на сервис удаления работника по id: {}", id);
        requirePositiveId(id);
        workerRepository.findById(id).ifPresentOrElse(
                worker -> {
                    workerRepository.delete(worker);
                    log.debug("Работник с id: {} успешно удален", id);
                },
                () -> log.debug("Работник с id: {} не найден", id)
        );
    }

    @Override
    public WorkerPage getAllWorkers(Map<String, String> filters, int page, int size, String sort, String order) {
        log.debug("Пришел запрос на сервис получения всех работников с фильтрами: {}, page: {}, size: {}, sort: {}, order: {}",
                filters, page, size, sort, order);
        var workerPageResult = workerRepository.findPage(filters, page, size, sort, order);
        return new WorkerPage(
                workerPageResult.page(),
                workerPageResult.size(),
                workerPageResult.totalElements(),
                workerPageResult.totalPages(),
                workerPageResult.items().stream().map(workerMapper::toDto).toList()
        );
    }

    @Override
    public void deleteAllWorkersWithPerson(Person person) {
        log.debug("Удаление всех работников с person={}", person);
        List<WorkerEntity> workers = workerRepository.findAllByPersonEquivalent(person);
        workerRepository.deleteAll(workers);
    }

    @Override
    public void deleteWorkerWithSalary(float salary) {
        log.debug("Удаление первого работника с salary={}", salary);
        Optional<WorkerEntity> worker = workerRepository.findFirstBySalary(salary);
        worker.ifPresent(workerRepository::delete);
    }

    @Override
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public double averageSalary() {
        return workerRepository.averageSalary();
    }

    @Override
    @Remove
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public void close() {
        log.debug("Stateful WorkerBusinessBean session closed");
    }

    private void applyOrganization(WorkerEntity entity, Long organizationId) {
        if (organizationId == null) {
            entity.setOrganization(null);
            return;
        }
        if (organizationId <= 0) {
            throw new BadRequestException(
                    "Некорректный параметр запроса",
                    "organizationId",
                    "organizationId должен быть > 0"
            );
        }
        OrganizationEntity organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new EmptyResultException(
                        "Организация с id " + organizationId + " не найдена"
                ));
        entity.setOrganization(organization);
    }

    private static void requirePositiveId(long id) {
        if (id <= 0) {
            throw new BadRequestException(
                    "Некорректный параметр запроса",
                    "id",
                    "id должен быть > 0"
            );
        }
    }
}
