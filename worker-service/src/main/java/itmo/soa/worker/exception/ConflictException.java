package itmo.soa.worker.exception;

public class ConflictException extends RuntimeException {

    private final String conflict;

    public ConflictException(String message) {
        this(message, message);
    }

    public ConflictException(String message, String conflict) {
        super(message);
        this.conflict = conflict;
    }

    public String getConflict() {
        return conflict;
    }
}
