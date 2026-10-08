package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.InternalServerError;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class NotImplementedExceptionMapper implements ExceptionMapper<NotImplementedException> {

    @Override
    public Response toResponse(NotImplementedException exception) {
        InternalServerError body = new InternalServerError();
        body.setStatus(501);
        body.setErrorCode("NOT_IMPLEMENTED");
        body.setMessage(exception.getMessage());
        return Response.status(501)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }
}
