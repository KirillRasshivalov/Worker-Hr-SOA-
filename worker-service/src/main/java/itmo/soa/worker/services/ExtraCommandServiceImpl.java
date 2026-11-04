package itmo.soa.worker.services;

import itmo.soa.worker.entity.WorkerEntity;
import itmo.soa.worker.repository.WorkerRepository;
import itmo.soa.workerhr.model.Person;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
@Slf4j
public class ExtraCommandServiceImpl implements ExtraCommandService {

    private WorkerRepository workerRepository;

    public ExtraCommandServiceImpl() {
    }

    @Inject
    public ExtraCommandServiceImpl(WorkerRepository workerRepository) {
        this.workerRepository = workerRepository;
    }

    @Override
    @Transactional
    public void deleteAllWorkersWithPerson(Person person) {
        log.debug("Пришел запрос на сервис удаления всех работников с человеком: {}", person);
        List<WorkerEntity> workersWithPerson = workerRepository.findAllByPersonEquivalent(person);
        if (workersWithPerson.isEmpty()) {
            log.debug("Нет работников с человеком: {}", person);
            return;
        }
        workerRepository.deleteAll(workersWithPerson);
        log.debug("Удалены все работники с человеком: {}", person);
    }

    @Override
    @Transactional
    public void deleteWorkerWithSalary(float salary) {
        log.debug("Пришел запрос на сервис удаления работника с зарплатой: {}", salary);
        Optional<WorkerEntity> worker = workerRepository.findFirstBySalary(salary);
        if (worker.isPresent()) {
            workerRepository.delete(worker.get());
            log.debug("Удален работник с зарплатой: {}", salary);
        } else {
            log.debug("Нет работника с зарплатой: {}", salary);
        }
    }

    @Override
    @Transactional
    public double averageSalary() {
        log.debug("Пришел запрос на сервис вычисления средней зарплаты");
        double averageSalary = workerRepository.averageSalary();
        log.debug("Средняя зарплата работников: {}", averageSalary);
        return averageSalary;
    }
}
