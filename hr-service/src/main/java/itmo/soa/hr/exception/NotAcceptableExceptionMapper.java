package itmo.soa.hr.exception;

import itmo.soa.workerhr.model.error.NotAcceptableError;
import jakarta.ws.rs.NotAcceptableException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class NotAcceptableExceptionMapper implements ExceptionMapper<NotAcceptableException> {

    @Override
    public Response toResponse(NotAcceptableException exception) {
        NotAcceptableError body = new NotAcceptableError(
                406,
                "NOT_ACCEPTABLE",
                "Клиент запросил неподдерживаемый формат ответа",
                null,
                MediaType.APPLICATION_XML
        );
        return Response.status(Response.Status.NOT_ACCEPTABLE)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
