package itmo.soa.hr.exception;

import itmo.soa.workerhr.model.error.BadGatewayError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class UpstreamBadGatewayExceptionMapper implements ExceptionMapper<UpstreamBadGatewayException> {

    @Override
    public Response toResponse(UpstreamBadGatewayException exception) {
        BadGatewayError body = new BadGatewayError(
                502,
                "UPSTREAM_ERROR",
                exception.getMessage(),
                "worker-service",
                exception.getUpstreamStatus(),
                truncate(exception.getUpstreamBody())
        );
        return Response.status(502)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= 2000 ? value : value.substring(0, 2000) + "...";
    }
}
