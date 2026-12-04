package itmo.soa.worker.ws;

import jakarta.websocket.server.ServerEndpointConfig;

public class WorkerWsConfigurator extends ServerEndpointConfig.Configurator {

    @Override
    public boolean checkOrigin(String originHeaderValue) {
        return true;
    }
}
