package itmo.soa.worker.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class EmptyResultExceptionMapper implements ExceptionMapper<EmptyResultException> {

    @Override
    public Response toResponse(EmptyResultException exception) {
        return Response.ok().build();
    }
}
