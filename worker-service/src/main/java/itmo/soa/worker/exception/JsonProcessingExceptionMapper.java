package itmo.soa.worker.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import itmo.soa.workerhr.model.error.BadRequestError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class JsonProcessingExceptionMapper implements ExceptionMapper<JsonProcessingException> {

    @Override
    public Response toResponse(JsonProcessingException exception) {
        BadRequestError body = new BadRequestError(
                400,
                "MALFORMED_BODY",
                "Некорректное тело запроса",
                null,
                exception.getOriginalMessage() != null
                        ? exception.getOriginalMessage()
                        : exception.getMessage()
        );
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
