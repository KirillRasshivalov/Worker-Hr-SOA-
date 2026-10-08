package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.BadRequestError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;


@Provider
public class JaxRsBadRequestExceptionMapper implements ExceptionMapper<jakarta.ws.rs.BadRequestException> {

    @Override
    public Response toResponse(jakarta.ws.rs.BadRequestException exception) {
        BadRequestError body = new BadRequestError(
                400,
                "BAD_REQUEST",
                "Некорректный параметр запроса",
                null,
                exception.getMessage()
        );
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
