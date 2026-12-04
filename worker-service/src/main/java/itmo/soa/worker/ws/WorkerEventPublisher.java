package itmo.soa.worker.ws;

import itmo.soa.workerhr.model.Worker;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;


@ApplicationScoped
public class WorkerEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(WorkerEventPublisher.class);

    private static final Jsonb JSONB = JsonbBuilder.create();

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
            Map<String, Object> root = new LinkedHashMap<>();
            root.put("type", "bulk");
            root.put("reason", reason);
            root.put("ts", System.currentTimeMillis());
            WorkerEventsEndpoint.broadcast(JSONB.toJson(root));
        } catch (Exception ex) {
            log.warn("Не удалось отправить bulk WebSocket-событие: {}", ex.getMessage());
        }
    }

    private void broadcast(String type, Worker worker, Long id) {
        try {
            Map<String, Object> root = new LinkedHashMap<>();
            root.put("type", type);
            root.put("ts", System.currentTimeMillis());
            if (id != null) {
                root.put("id", id);
            }
            if (worker != null) {
                root.put("worker", worker);
            }
            WorkerEventsEndpoint.broadcast(JSONB.toJson(root));
        } catch (Exception ex) {
            log.warn("Не удалось отправить WebSocket-событие {}: {}", type, ex.getMessage());
        }
    }
}
