package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.ConflictError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class ConflictExceptionMapper implements ExceptionMapper<ConflictException> {

    @Override
    public Response toResponse(ConflictException exception) {
        ConflictError body = new ConflictError(
                409,
                "STATE_CONFLICT",
                exception.getMessage(),
                exception.getConflict()
        );
        return Response.status(Response.Status.CONFLICT)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
