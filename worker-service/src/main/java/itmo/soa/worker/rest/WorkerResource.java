package itmo.soa.worker.rest;

import itmo.soa.worker.ws.WorkerEventPublisher;
import itmo.soa.workerhr.ejb.WorkerBusinessRemote;
import itmo.soa.workerhr.model.CoordinatesPatch;
import itmo.soa.workerhr.model.Worker;
import itmo.soa.workerhr.model.WorkerPage;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Path("/workers")
@Produces(MediaType.APPLICATION_XML)
@RequestScoped
public class WorkerResource {

    private static final Set<String> RESERVED_PARAMS = Set.of("page", "size", "sort", "order");

    @EJB(lookup = "java:global/worker-ejb/WorkerBusinessBean!itmo.soa.workerhr.ejb.WorkerBusinessRemote")
    private WorkerBusinessRemote workerService;

    @Inject
    private WorkerEventPublisher events;

    public WorkerResource() {
    }

    @GET
    public WorkerPage getAllWorkers(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("10") int size,
            @QueryParam("sort") String sort,
            @QueryParam("order") @DefaultValue("asc") String order,
            @Context UriInfo uriInfo
    ) {
        Map<String, String> filters = new HashMap<>();
        uriInfo.getQueryParameters().forEach((key, values) -> {
            if (!RESERVED_PARAMS.contains(key) && values != null && !values.isEmpty()) {
                filters.put(key, values.get(0));
            }
        });
        return workerService.getAllWorkers(filters, page, size, sort, order);
    }

    @GET
    @Path("/{worker-id}")
    public Worker getWorkerById(@PathParam("worker-id") long id) {
        return workerService.getWorkerById(id);
    }

    @POST
    @Consumes(MediaType.APPLICATION_XML)
    public Response addNewWorker(@Valid Worker worker) {
        Worker created = workerService.addNewWorker(worker);
        events.created(created);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{worker-id}")
    @Consumes(MediaType.APPLICATION_XML)
    public Worker updateWorker(@PathParam("worker-id") long id, @Valid Worker worker) {
        Worker updated = workerService.updateWorker(id, worker);
        events.updated(updated);
        return updated;
    }

    @PATCH
    @Path("/{worker-id}")
    @Consumes(MediaType.APPLICATION_XML)
    public Worker patchCoordinates(@PathParam("worker-id") long id, @Valid CoordinatesPatch coordinates) {
        Worker updated = workerService.patchCoordinates(id, coordinates);
        events.updated(updated);
        return updated;
    }

    @DELETE
    @Path("/{worker-id}")
    public Response deleteWorker(@PathParam("worker-id") long id) {
        workerService.deleteWorker(id);
        events.deleted(id);
        return Response.ok().build();
    }

    @PreDestroy
    void releaseStatefulBean() {
        if (workerService != null) {
            workerService.close();
        }
    }
}
