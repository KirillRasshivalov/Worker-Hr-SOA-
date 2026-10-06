package itmo.soa.hr.exception;

import itmo.soa.workerhr.model.error.ServiceUnavailableError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class UpstreamUnavailableExceptionMapper implements ExceptionMapper<UpstreamUnavailableException> {

    @Override
    public Response toResponse(UpstreamUnavailableException exception) {
        ServiceUnavailableError body = new ServiceUnavailableError(
                503,
                "WORKER_SERVICE_UNAVAILABLE",
                exception.getMessage(),
                "worker-service"
        );
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
