package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.BadRequestError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class BadRequestExceptionMapper implements ExceptionMapper<BadRequestException> {

    @Override
    public Response toResponse(BadRequestException exception) {
        BadRequestError body = new BadRequestError(
                400,
                exception.getErrorCode(),
                exception.getMessage(),
                exception.getParameter(),
                exception.getReason()
        );
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
