package itmo.soa.worker.exception;

public class EmptyResultException extends RuntimeException {

    public EmptyResultException() {
        super("Empty result");
    }

    public EmptyResultException(String message) {
        super(message);
    }
}
