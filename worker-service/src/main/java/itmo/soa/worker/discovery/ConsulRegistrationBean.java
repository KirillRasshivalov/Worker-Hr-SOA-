package itmo.soa.worker.discovery;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Singleton
@Startup
public class ConsulRegistrationBean {

    private static final Logger log = LoggerFactory.getLogger(ConsulRegistrationBean.class);

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private String consulUrl;
    private String serviceId;

    @PostConstruct
    public void register() {
        consulUrl = env("CONSUL_URL", "http://consul:8500");
        serviceId = env("WORKER_SERVICE_ID", "worker-service-1");
        String serviceName = env("WORKER_SERVICE_NAME", "worker-service");
        String address = env("WORKER_SERVICE_ADDRESS", "payara-worker");
        int port = Integer.parseInt(env("WORKER_SERVICE_PORT", "8181"));

        String payload = """
                {
                  "ID": "%s",
                  "Name": "%s",
                  "Address": "%s",
                  "Port": %d,
                  "Tags": ["https", "jax-rs", "ejb"],
                  "Check": {
                    "TCP": "%s:%d",
                    "Interval": "10s",
                    "Timeout": "3s",
                    "DeregisterCriticalServiceAfter": "1m"
                  }
                }
                """.formatted(serviceId, serviceName, address, port, address, port);

        callConsul("/v1/agent/service/register", "PUT", payload);
        log.info("Worker зарегистрирован в Consul: {} -> {}:{}", serviceId, address, port);
    }

    @PreDestroy
    public void deregister() {
        if (serviceId != null) {
            callConsul("/v1/agent/service/deregister/" + serviceId, "PUT", "");
        }
    }

    private void callConsul(String path, String method, String payload) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(consulUrl + path))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json");
            HttpRequest request = builder.method(method,
                    payload.isBlank()
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                log.warn("Consul registration HTTP {}: {}",
                        response.statusCode(), response.body());
            }
        } catch (Exception ex) {
            log.warn("Consul недоступен: {}", ex.getMessage());
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
