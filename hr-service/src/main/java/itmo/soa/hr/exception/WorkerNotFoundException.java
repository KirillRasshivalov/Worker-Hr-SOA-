package itmo.soa.hr.exception;


public class WorkerNotFoundException extends RuntimeException {

    private final long workerId;

    public WorkerNotFoundException(long workerId) {
        super("Worker not found: id=" + workerId);
        this.workerId = workerId;
    }

    public long getWorkerId() {
        return workerId;
    }
}
