package itmo.soa.hr.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import itmo.soa.hr.config.WorkerServiceConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;


@Component
public class ConsulDiscoveryClient {

    private static final Logger log = LoggerFactory.getLogger(ConsulDiscoveryClient.class);

    private final String consulUrl;
    private final String serviceName;
    private final WorkerServiceConfig fallback;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final AtomicInteger cursor = new AtomicInteger();

    public ConsulDiscoveryClient(
            @Value("${consul.url:http://localhost:8500}") String consulUrl,
            @Value("${worker.service.name:worker-service}") String serviceName,
            WorkerServiceConfig fallback,
            ObjectMapper objectMapper
    ) {
        this.consulUrl = stripTrailingSlash(consulUrl);
        this.serviceName = serviceName;
        this.fallback = fallback;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    public String nextWorkerBaseUrl() {
        List<String> instances = discover();
        if (instances.isEmpty()) {
            return fallback.getBaseUrl();
        }
        int index = Math.floorMod(cursor.getAndIncrement(), instances.size());
        return instances.get(index);
    }

    private List<String> discover() {
        try {
            URI uri = URI.create(consulUrl + "/v1/health/service/" + serviceName + "?passing=true");
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Consul вернул HTTP {}, используется fallback", response.statusCode());
                return List.of();
            }

            JsonNode root = objectMapper.readTree(response.body());
            List<String> result = new ArrayList<>();
            for (JsonNode item : root) {
                JsonNode service = item.path("Service");
                String address = service.path("Address").asText();
                int port = service.path("Port").asInt();
                if (address.isBlank()) {
                    address = item.path("Node").path("Address").asText();
                }
                if (!address.isBlank() && port > 0) {
                    result.add("https://" + address + ":" + port);
                }
            }
            return result;
        } catch (Exception ex) {
            log.warn("Consul недоступен ({}), используется fallback {}",
                    ex.getMessage(), fallback.getBaseUrl());
            return List.of();
        }
    }

    private static String stripTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
