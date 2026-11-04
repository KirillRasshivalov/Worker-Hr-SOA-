package itmo.soa.hr.client;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import itmo.soa.hr.config.WorkerServiceConfig;
import itmo.soa.hr.exception.UpstreamBadGatewayException;
import itmo.soa.hr.exception.UpstreamUnavailableException;
import itmo.soa.hr.exception.WorkerNotFoundException;
import itmo.soa.workerhr.model.Worker;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.io.IOException;
import java.util.Optional;

@ApplicationScoped
public class WorkerApiClient {

    private WorkerServiceConfig config;
    private XmlMapper xmlMapper;

    // Required for CDI client proxy (@ApplicationScoped)
    public WorkerApiClient() {
    }

    @Inject
    public WorkerApiClient(WorkerServiceConfig config) {
        this.config = config;
        this.xmlMapper = new XmlMapper();
        this.xmlMapper.registerModule(new JavaTimeModule());
        this.xmlMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public Optional<Worker> findWorker(long id) {
        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(config.getBaseUrl())
                    .path("workers")
                    .path(Long.toString(id))
                    .request(MediaType.APPLICATION_XML)
                    .get();
            return readWorkerResponse(response, false);
        } catch (ProcessingException ex) {
            throw new UpstreamUnavailableException(
                    "worker-service временно недоступен",
                    ex
            );
        }
    }

    public Worker updateWorker(long id, Worker worker) {
        try (Client client = ClientBuilder.newClient()) {
            String payload;
            try {
                payload = xmlMapper.writeValueAsString(worker);
            } catch (IOException ex) {
                throw new UpstreamBadGatewayException(
                        "Не удалось сериализовать Worker для worker-service",
                        null,
                        ex.getMessage()
                );
            }

            Response response = client.target(config.getBaseUrl())
                    .path("workers")
                    .path(Long.toString(id))
                    .request(MediaType.APPLICATION_XML)
                    .put(Entity.entity(payload, MediaType.APPLICATION_XML));

            return readWorkerResponse(response, true)
                    .orElseThrow(() -> new WorkerNotFoundException(id));
        } catch (ProcessingException ex) {
            throw new UpstreamUnavailableException(
                    "worker-service временно недоступен",
                    ex
            );
        }
    }

    private Optional<Worker> readWorkerResponse(Response response, boolean put) {
        try (response) {
            int status = response.getStatus();
            String body = response.hasEntity() ? response.readEntity(String.class) : "";
            if (body == null) {
                body = "";
            }
            if (status == Response.Status.OK.getStatusCode()
                    || status == Response.Status.CREATED.getStatusCode()) {
                if (body.isBlank()) {
                    return Optional.empty();
                }
                try {
                    return Optional.of(xmlMapper.readValue(body, Worker.class));
                } catch (IOException ex) {
                    throw new UpstreamBadGatewayException(
                            "worker-service вернул невалидный XML",
                            status,
                            body
                    );
                }
            }
            if (status == Response.Status.NOT_FOUND.getStatusCode()) {
                return Optional.empty();
            }
            if (status == Response.Status.SERVICE_UNAVAILABLE.getStatusCode()
                    || status == Response.Status.GATEWAY_TIMEOUT.getStatusCode()) {
                throw new UpstreamUnavailableException(
                        "worker-service временно недоступен (HTTP " + status + ")"
                );
            }
            throw new UpstreamBadGatewayException(
                    put
                            ? "Ошибка при обновлении Worker в worker-service"
                            : "Ошибка при получении Worker из worker-service",
                    status,
                    body
            );
        }
    }
}
