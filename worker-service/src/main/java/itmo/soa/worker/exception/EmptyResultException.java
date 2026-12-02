package itmo.soa.worker.exception;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = false)
public class EmptyResultException extends RuntimeException {

    public EmptyResultException() {
        super("Empty result");
    }

    public EmptyResultException(String message) {
        super(message);
    }
}
