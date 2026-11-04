package itmo.soa.hr.service;

import itmo.soa.hr.client.WorkerApiClient;
import itmo.soa.hr.exception.ConflictException;
import itmo.soa.hr.exception.WorkerNotFoundException;
import itmo.soa.workerhr.model.Status;
import itmo.soa.workerhr.model.Worker;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

@ApplicationScoped
public class HrServiceImpl implements HrService {

    private static final Logger log = LoggerFactory.getLogger(HrServiceImpl.class);

    private WorkerApiClient workerApiClient;

    public HrServiceImpl() {
    }

    @Inject
    public HrServiceImpl(WorkerApiClient workerApiClient) {
        this.workerApiClient = workerApiClient;
    }

    @Override
    public Worker fire(long workerId) {
        log.info("Fire worker id={}", workerId);
        Worker worker = workerApiClient.findWorker(workerId)
                .orElseThrow(() -> new WorkerNotFoundException(workerId));
        if (worker.getStatus() == Status.FIRED) {
            throw new ConflictException(
                    "Работник уже уволен"
            );
        }
        worker.setStatus(Status.FIRED);
        worker.setOrganizationId(null);
        return workerApiClient.updateWorker(workerId, worker);
    }

    @Override
    public Worker move(long workerId, long organizationIdFrom, long organizationIdTo) {
        log.info("Перемещение id={} from={} to={}", workerId, organizationIdFrom, organizationIdTo);
        Worker worker = workerApiClient.findWorker(workerId)
                .orElseThrow(() -> new WorkerNotFoundException(workerId));
        if (!Objects.equals(worker.getOrganizationId(), organizationIdFrom)) {
            throw new ConflictException(
                    "Сотрудник не состоит в организации-источнике",
                    "Ожидалась organizationId=" + organizationIdFrom
                            + ", фактически organizationId=" + worker.getOrganizationId()
            );
        }
        worker.setOrganizationId(organizationIdTo);
        return workerApiClient.updateWorker(workerId, worker);
    }
}
