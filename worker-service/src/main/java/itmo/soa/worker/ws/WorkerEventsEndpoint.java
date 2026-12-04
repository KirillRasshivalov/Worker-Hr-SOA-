package itmo.soa.worker.ws;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Live-канал событий Worker. Клиент держит одно WS-соединение и обновляет UI
 * по JSON-событиям, без перерисовки сырым XML/HTML ответом.
 */
@ServerEndpoint(value = "/ws/workers", configurator = WorkerWsConfigurator.class)
public class WorkerEventsEndpoint {

    private static final Logger log = LoggerFactory.getLogger(WorkerEventsEndpoint.class);
    private static final Set<Session> SESSIONS = ConcurrentHashMap.newKeySet();

    @OnOpen
    public void onOpen(Session session) {
        SESSIONS.add(session);
        session.setMaxIdleTimeout(0);
        try {
            session.getBasicRemote().sendText(
                    "{\"type\":\"connected\",\"channel\":\"workers\",\"clients\":" + SESSIONS.size() + "}"
            );
        } catch (IOException ex) {
            log.warn("Не удалось отправить hello по WebSocket: {}", ex.getMessage());
        }
        log.info("WebSocket client connected: {} (total={})", session.getId(), SESSIONS.size());
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        // Клиент может пинговать "ping" — отвечаем pong, чтобы держать канал живым.
        if (message != null && message.toLowerCase().contains("ping")) {
            try {
                session.getBasicRemote().sendText("{\"type\":\"pong\"}");
            } catch (IOException ignored) {
                // ignore
            }
        }
    }

    @OnClose
    public void onClose(Session session) {
        SESSIONS.remove(session);
        log.info("WebSocket client disconnected: {} (total={})", session.getId(), SESSIONS.size());
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.warn("WebSocket error on {}: {}", session != null ? session.getId() : "?", error.getMessage());
        if (session != null) {
            SESSIONS.remove(session);
        }
    }

    public static void broadcast(String json) {
        for (Session session : SESSIONS) {
            if (session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(json);
                } catch (IOException ex) {
                    log.debug("Broadcast failed for {}: {}", session.getId(), ex.getMessage());
                }
            }
        }
    }

    public static int clientCount() {
        return SESSIONS.size();
    }
}
