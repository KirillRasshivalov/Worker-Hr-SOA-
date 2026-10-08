package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.ConflictError;
import itmo.soa.workerhr.model.error.InternalServerError;
import itmo.soa.workerhr.model.error.ServiceUnavailableError;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Provider
public class PersistenceExceptionMapper implements ExceptionMapper<PersistenceException> {

    private static final Logger log = LoggerFactory.getLogger(PersistenceExceptionMapper.class);

    @Override
    public Response toResponse(PersistenceException exception) {
        if (isConnectivityFailure(exception)) {
            ServiceUnavailableError body = new ServiceUnavailableError(
                    503,
                    "DATABASE_UNAVAILABLE",
                    "Сервис временно недоступен (БД)",
                    "database"
            );
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .type(MediaType.APPLICATION_XML)
                    .entity(body)
                    .build();
        }

        if (exception instanceof EntityExistsException || isConstraintViolation(exception)) {
            ConflictError body = new ConflictError(
                    409,
                    "STATE_CONFLICT",
                    "Конфликт состояния или нарушение целостности данных",
                    rootMessage(exception)
            );
            return Response.status(Response.Status.CONFLICT)
                    .type(MediaType.APPLICATION_XML)
                    .entity(body)
                    .build();
        }

        log.error("Unhandled persistence error", exception);
        InternalServerError body = new InternalServerError(
                500,
                "INTERNAL_ERROR",
                "Внутренняя ошибка сервера"
        );
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }

    private static boolean isConnectivityFailure(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String name = current.getClass().getName().toLowerCase();
            String message = current.getMessage() != null ? current.getMessage().toLowerCase() : "";
            if (name.contains("jdbc")
                    || name.contains("sql")
                    || name.contains("datasourc")
                    || message.contains("connection")
                    || message.contains("unable to acquire")
                    || message.contains("could not open connection")) {
                if (message.contains("constraint") || message.contains("unique") || message.contains("duplicate")) {
                    return false;
                }
                if (name.contains("sqlexception") || name.contains("jdbc") || name.contains("datasourc")
                        || message.contains("connection")) {
                    return !message.contains("constraint") && !message.contains("unique");
                }
            }
            current = current.getCause();
        }
        return false;
    }

    private static boolean isConstraintViolation(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String message = current.getMessage() != null ? current.getMessage().toLowerCase() : "";
            String name = current.getClass().getName().toLowerCase();
            if (message.contains("constraint")
                    || message.contains("unique")
                    || message.contains("duplicate")
                    || name.contains("constraintviolation")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }
}
