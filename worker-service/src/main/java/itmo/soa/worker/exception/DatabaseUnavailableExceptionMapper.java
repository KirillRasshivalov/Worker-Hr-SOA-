package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.ServiceUnavailableError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class DatabaseUnavailableExceptionMapper implements ExceptionMapper<DatabaseUnavailableException> {

    @Override
    public Response toResponse(DatabaseUnavailableException exception) {
        ServiceUnavailableError body = new ServiceUnavailableError(
                503,
                "DATABASE_UNAVAILABLE",
                exception.getMessage() != null
                        ? exception.getMessage()
                        : "Сервис временно недоступен (БД)",
                "database"
        );
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
