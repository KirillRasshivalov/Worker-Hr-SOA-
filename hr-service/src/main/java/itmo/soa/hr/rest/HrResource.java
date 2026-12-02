package itmo.soa.hr.rest;

import itmo.soa.hr.config.WorkerServiceConfig;
import itmo.soa.hr.exception.BadRequestException;
import itmo.soa.hr.service.HrService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

import java.net.URI;

@Path("/hr")
@Produces(MediaType.APPLICATION_XML)
@RequestScoped
public class HrResource {

    private HrService hrService;
    private WorkerServiceConfig workerServiceConfig;

    public HrResource() {
    }

    @Inject
    public HrResource(HrService hrService, WorkerServiceConfig workerServiceConfig) {
        this.hrService = hrService;
        this.workerServiceConfig = workerServiceConfig;
    }

    @POST
    @Path("/fire/{id}")
    public Response fireWorker(@PathParam("id") long id) {
        requirePositiveId(id, "id");
        hrService.fire(id);
        return seeOtherWorker(id);
    }

    @POST
    @Path("/move/{worker-id}/{id-from}/{id-to}")
    public Response moveWorker(
            @PathParam("worker-id") long workerId,
            @PathParam("id-from") long idFrom,
            @PathParam("id-to") long idTo
    ) {
        requirePositiveId(workerId, "worker-id");
        if (idFrom < 0) {
            throw badId("id-from");
        }
        if (idTo < 0) {
            throw badId("id-to");
        }
        hrService.move(workerId, idFrom, idTo);
        return seeOtherWorker(workerId);
    }

    private Response seeOtherWorker(long workerId) {
        URI location = UriBuilder
                .fromUri(workerServiceConfig.getPublicBaseUrl())
                .path("workers")
                .path(Long.toString(workerId))
                .build();
        return Response.seeOther(location).build();
    }

    private static void requirePositiveId(long id, String parameter) {
        if (id <= 0) {
            throw badId(parameter);
        }
    }

    private static BadRequestException badId(String parameter) {
        return new BadRequestException(
                "Некорректный параметр запроса",
                parameter,
                "Параметр '" + parameter + "' должен быть положительным числом"
        );
    }
}
