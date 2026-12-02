package itmo.soa.hr.rest;

import itmo.soa.hr.config.WorkerServiceConfig;
import itmo.soa.hr.exception.BadRequestException;
import itmo.soa.hr.service.HrService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping(path = "/hr", produces = MediaType.APPLICATION_XML_VALUE)
@CrossOrigin(origins = "*", exposedHeaders = {HttpHeaders.LOCATION, "X-HR-Instance"})
public class HrController {

    private final HrService hrService;
    private final WorkerServiceConfig workerConfig;

    public HrController(
            HrService hrService,
            WorkerServiceConfig workerConfig
    ) {
        this.hrService = hrService;
        this.workerConfig = workerConfig;
    }

    @PostMapping("/fire/{id}")
    public ResponseEntity<Void> fire(@PathVariable("id") long id) {
        requirePositive(id, "id");
        hrService.fire(id);
        return seeOther(id);
    }

    @PostMapping("/move/{workerId}/{idFrom}/{idTo}")
    public ResponseEntity<Void> move(
            @PathVariable("workerId") long workerId,
            @PathVariable("idFrom") long idFrom,
            @PathVariable("idTo") long idTo
    ) {
        requirePositive(workerId, "worker-id");
        requirePositive(idFrom, "id-from");
        requirePositive(idTo, "id-to");
        hrService.move(workerId, idFrom, idTo);
        return seeOther(workerId);
    }

    private ResponseEntity<Void> seeOther(long workerId) {
        URI location = URI.create(workerConfig.getPublicBaseUrl() + "/workers/" + workerId);
        return ResponseEntity.status(HttpStatus.SEE_OTHER)
                .location(location)
                .build();
    }

    private static void requirePositive(long id, String parameter) {
        if (id <= 0) {
            throw new BadRequestException(
                    "Некорректный параметр запроса",
                    parameter,
                    "Параметр '" + parameter + "' должен быть положительным числом"
            );
        }
    }
}
