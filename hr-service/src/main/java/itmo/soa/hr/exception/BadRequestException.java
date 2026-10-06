package itmo.soa.hr.exception;

public class BadRequestException extends RuntimeException {

    private final String parameter;
    private final String reason;
    private final String errorCode;

    public BadRequestException(String message, String parameter, String reason) {
        this("TYPE_MISMATCH", message, parameter, reason);
    }

    public BadRequestException(String errorCode, String message, String parameter, String reason) {
        super(message);
        this.errorCode = errorCode;
        this.parameter = parameter;
        this.reason = reason;
    }

    public String getParameter() {
        return parameter;
    }

    public String getReason() {
        return reason;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
