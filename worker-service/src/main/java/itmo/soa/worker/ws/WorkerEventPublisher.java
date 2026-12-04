package itmo.soa.worker.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import itmo.soa.workerhr.model.Worker;
import jakarta.enterprise.context.ApplicationScoped;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Публикует изменения Worker в WebSocket-канал для live-UI.
 */
@ApplicationScoped
public class WorkerEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(WorkerEventPublisher.class);

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public void created(Worker worker) {
        broadcast("created", worker, worker != null ? worker.getId() : null);
    }

    public void updated(Worker worker) {
        broadcast("updated", worker, worker != null ? worker.getId() : null);
    }

    public void deleted(long id) {
        broadcast("deleted", null, id);
    }

    public void bulkChanged(String reason) {
        try {
            ObjectNode root = mapper.createObjectNode();
            root.put("type", "bulk");
            root.put("reason", reason);
            root.put("ts", System.currentTimeMillis());
            WorkerEventsEndpoint.broadcast(mapper.writeValueAsString(root));
        } catch (Exception ex) {
            log.warn("Не удалось отправить bulk WebSocket-событие: {}", ex.getMessage());
        }
    }

    private void broadcast(String type, Worker worker, Long id) {
        try {
            ObjectNode root = mapper.createObjectNode();
            root.put("type", type);
            root.put("ts", System.currentTimeMillis());
            if (id != null) {
                root.put("id", id);
            }
            if (worker != null) {
                root.set("worker", mapper.valueToTree(worker));
            }
            WorkerEventsEndpoint.broadcast(mapper.writeValueAsString(root));
        } catch (Exception ex) {
            log.warn("Не удалось отправить WebSocket-событие {}: {}", type, ex.getMessage());
        }
    }
}
