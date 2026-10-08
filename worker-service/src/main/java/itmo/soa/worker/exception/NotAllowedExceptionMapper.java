package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.MethodNotAllowedError;
import jakarta.ws.rs.NotAllowedException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.stream.Collectors;

@Provider
public class NotAllowedExceptionMapper implements ExceptionMapper<NotAllowedException> {

    @Override
    public Response toResponse(NotAllowedException exception) {
        String supported = exception.getResponse() != null && exception.getResponse().getAllowedMethods() != null
                ? exception.getResponse().getAllowedMethods().stream().sorted().collect(Collectors.joining(", "))
                : null;

        MethodNotAllowedError body = new MethodNotAllowedError(
                405,
                "METHOD_NOT_ALLOWED",
                "Метод не поддерживается",
                null,
                supported
        );

        Response.ResponseBuilder builder = Response.status(Response.Status.METHOD_NOT_ALLOWED)
                .type(MediaType.APPLICATION_XML)
                .entity(body);
        if (exception.getResponse() != null && exception.getResponse().getAllowedMethods() != null) {
            builder.allow(exception.getResponse().getAllowedMethods());
        }
        return builder.build();
    }
}
