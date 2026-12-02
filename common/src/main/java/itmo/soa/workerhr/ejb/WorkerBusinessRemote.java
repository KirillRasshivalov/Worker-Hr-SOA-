package itmo.soa.workerhr.ejb;

import itmo.soa.workerhr.model.CoordinatesPatch;
import itmo.soa.workerhr.model.Person;
import itmo.soa.workerhr.model.Worker;
import itmo.soa.workerhr.model.WorkerPage;
import jakarta.ejb.Remote;

import java.util.Map;


@Remote
public interface WorkerBusinessRemote {

    Worker addNewWorker(Worker worker);

    Worker getWorkerById(long id);

    Worker updateWorker(long id, Worker worker);

    Worker patchCoordinates(long id, CoordinatesPatch coordinates);

    void deleteWorker(long id);

    WorkerPage getAllWorkers(Map<String, String> filters, int page, int size, String sort, String order);

    void deleteAllWorkersWithPerson(Person person);

    void deleteWorkerWithSalary(float salary);

    double averageSalary();

    void close();
}
