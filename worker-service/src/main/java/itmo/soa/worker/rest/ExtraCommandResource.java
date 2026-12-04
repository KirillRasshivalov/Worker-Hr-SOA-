package itmo.soa.worker.rest;

import itmo.soa.worker.ws.WorkerEventPublisher;
import itmo.soa.workerhr.ejb.WorkerBusinessRemote;
import itmo.soa.workerhr.model.Country;
import itmo.soa.workerhr.model.EyeColor;
import itmo.soa.workerhr.model.HairColor;
import itmo.soa.workerhr.model.Location;
import itmo.soa.workerhr.model.Person;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/extra")
@Produces(MediaType.APPLICATION_XML)
@RequestScoped
public class ExtraCommandResource {

    @EJB(lookup = "java:global/worker-ejb/WorkerBusinessBean!itmo.soa.workerhr.ejb.WorkerBusinessRemote")
    private WorkerBusinessRemote workerBusiness;

    @Inject
    private WorkerEventPublisher events;

    @DELETE
    @Path("/delete-all-workers-with-person")
    public Response deleteAllWorkersWithPerson(
            @QueryParam("height") int height,
            @QueryParam("eyeColor") EyeColor eyeColor,
            @QueryParam("hairColor") HairColor hairColor,
            @QueryParam("nationality") Country nationality,
            @QueryParam("location.x") Long locationX,
            @QueryParam("location.y") Float locationY,
            @QueryParam("location.z") Integer locationZ,
            @QueryParam("location.name") String locationName
    ) {
        Person person = new Person();
        person.setHeight(height);
        person.setEyeColor(eyeColor);
        person.setHairColor(hairColor);
        person.setNationality(nationality);
        if (locationX != null || locationY != null || locationZ != null || locationName != null) {
            Location location = new Location();
            location.setX(locationX != null ? locationX : 0L);
            location.setY(locationY != null ? locationY : 0f);
            location.setZ(locationZ != null ? locationZ : 0);
            location.setName(locationName);
            person.setLocation(location);
        }
        workerBusiness.deleteAllWorkersWithPerson(person);
        events.bulkChanged("delete-all-workers-with-person");
        return Response.ok().build();
    }

    @DELETE
    @Path("/delete-worker-with-salary")
    public Response deleteWorkerWithSalary(@QueryParam("salary") float salary) {
        workerBusiness.deleteWorkerWithSalary(salary);
        events.bulkChanged("delete-worker-with-salary");
        return Response.ok().build();
    }

    @GET
    @Path("/average-salary")
    public double averageSalary() {
        return workerBusiness.averageSalary();
    }

    @PreDestroy
    void releaseStatefulBean() {
        if (workerBusiness != null) {
            workerBusiness.close();
        }
    }
}
