package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.InternalServerError;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Provider
public class GenericExceptionMapper implements ExceptionMapper<Exception> {

    private static final Logger log = LoggerFactory.getLogger(GenericExceptionMapper.class);

    @Override
    public Response toResponse(Exception exception) {
        if (exception instanceof WebApplicationException webEx) {
            Response original = webEx.getResponse();
            if (original != null && original.hasEntity()) {
                return original;
            }
            int status = original != null ? original.getStatus() : 500;
            InternalServerError body = new InternalServerError(
                    status,
                    "HTTP_ERROR",
                    webEx.getMessage() != null ? webEx.getMessage() : "HTTP error"
            );
            return Response.status(status)
                    .type(MediaType.APPLICATION_XML)
                    .entity(body)
                    .build();
        }

        log.error("Unhandled exception in worker-service", exception);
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
}
