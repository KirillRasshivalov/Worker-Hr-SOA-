package itmo.soa.worker.rest;

import itmo.soa.worker.mapper.PersonMapper;
import itmo.soa.worker.services.ExtraCommandService;
import itmo.soa.workerhr.model.Country;
import itmo.soa.workerhr.model.EyeColor;
import itmo.soa.workerhr.model.HairColor;
import itmo.soa.workerhr.model.Person;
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

    @Inject
    private ExtraCommandService extraCommandService;

    @Inject
    private PersonMapper personMapper;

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
        Person person = personMapper.fromQueryParams(
                height, eyeColor, hairColor, nationality,
                locationX, locationY, locationZ, locationName
        );
        extraCommandService.deleteAllWorkersWithPerson(person);
        return Response.ok().build();
    }

    @DELETE
    @Path("/delete-worker-with-salary")
    public Response deleteWorkerWithSalary(@QueryParam("salary") float salary) {
        extraCommandService.deleteWorkerWithSalary(salary);
        return Response.ok().build();
    }

    @GET
    @Path("/average-salary")
    public double averageSalary() {
        return extraCommandService.averageSalary();
    }
}
