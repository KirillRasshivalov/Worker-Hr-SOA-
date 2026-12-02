package itmo.soa.worker.exception;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = false)
public class BadRequestException extends RuntimeException {

    private final String errorCode;
    private final String parameter;
    private final String reason;

    public BadRequestException(String message, String parameter, String reason) {
        this("TYPE_MISMATCH", message, parameter, reason);
    }

    public BadRequestException(String errorCode, String message, String parameter, String reason) {
        super(message);
        this.errorCode = errorCode;
        this.parameter = parameter;
        this.reason = reason;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getParameter() {
        return parameter;
    }

    public String getReason() {
        return reason;
    }
}
