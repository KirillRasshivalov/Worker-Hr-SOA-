package itmo.soa.hr.config;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class WorkerServiceConfig {

    private String baseUrl;

    @PostConstruct
    void init() {
        String fromEnv = System.getenv("WORKER_SERVICE_BASE_URL");
        String fromProp = System.getProperty("worker.service.base-url");
        if (fromProp != null && !fromProp.isBlank()) {
            baseUrl = fromProp;
        } else if (fromEnv != null && !fromEnv.isBlank()) {
            baseUrl = fromEnv;
        } else {
            baseUrl = "https://localhost:8181";
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
    }

    public String getBaseUrl() {
        return baseUrl;
    }
}