package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.NotFoundError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class EmptyResultExceptionMapper implements ExceptionMapper<EmptyResultException> {

    @Override
    public Response toResponse(EmptyResultException exception) {
        String message = exception.getMessage() != null && !exception.getMessage().isBlank()
                ? exception.getMessage()
                : "Ресурс не найден";
        NotFoundError body = new NotFoundError(
                404,
                "NOT_FOUND",
                message,
                null,
                null
        );
        return Response.status(Response.Status.NOT_FOUND)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
