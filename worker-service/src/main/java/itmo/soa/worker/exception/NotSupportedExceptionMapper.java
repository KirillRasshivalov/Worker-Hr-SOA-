package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.UnsupportedMediaTypeError;
import jakarta.ws.rs.NotSupportedException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class NotSupportedExceptionMapper implements ExceptionMapper<NotSupportedException> {

    @Override
    public Response toResponse(NotSupportedException exception) {
        UnsupportedMediaTypeError body = new UnsupportedMediaTypeError(
                415,
                "UNSUPPORTED_MEDIA_TYPE",
                "Неподдерживаемый Content-Type",
                null,
                MediaType.APPLICATION_XML
        );
        return Response.status(Response.Status.UNSUPPORTED_MEDIA_TYPE)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
