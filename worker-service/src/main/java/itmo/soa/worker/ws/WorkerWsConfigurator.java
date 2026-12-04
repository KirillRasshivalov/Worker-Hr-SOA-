package itmo.soa.worker.ws;

import jakarta.websocket.server.ServerEndpointConfig;

/**
 * Разрешает подключение к WebSocket с любого Origin (клиент на nginx :8091).
 */
public class WorkerWsConfigurator extends ServerEndpointConfig.Configurator {

    @Override
    public boolean checkOrigin(String originHeaderValue) {
        return true;
    }
}
