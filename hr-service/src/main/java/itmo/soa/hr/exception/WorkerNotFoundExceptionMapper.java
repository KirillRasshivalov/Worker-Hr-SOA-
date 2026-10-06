package itmo.soa.hr.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class WorkerNotFoundExceptionMapper implements ExceptionMapper<WorkerNotFoundException> {

    @Override
    public Response toResponse(WorkerNotFoundException exception) {
        return Response.ok().build();
    }
}
