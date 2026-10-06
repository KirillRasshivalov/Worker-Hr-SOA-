package itmo.soa.hr.exception;

public class UpstreamBadGatewayException extends RuntimeException {

    private final Integer upstreamStatus;
    private final String upstreamBody;

    public UpstreamBadGatewayException(String message, Integer upstreamStatus, String upstreamBody) {
        super(message);
        this.upstreamStatus = upstreamStatus;
        this.upstreamBody = upstreamBody;
    }

    public Integer getUpstreamStatus() {
        return upstreamStatus;
    }

    public String getUpstreamBody() {
        return upstreamBody;
    }
}
