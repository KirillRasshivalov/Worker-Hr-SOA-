package itmo.soa.hr.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class WorkerServiceConfig {

    private final String baseUrl;
    private final String publicBaseUrl;

    public WorkerServiceConfig(
            @Value("${worker.service.fallback-url:https://localhost:8181}") String baseUrl,
            @Value("${worker.service.public-url:https://localhost:8181}") String publicBaseUrl
    ) {
        this.baseUrl = stripTrailingSlash(baseUrl);
        this.publicBaseUrl = stripTrailingSlash(publicBaseUrl);
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getPublicBaseUrl() {
        return publicBaseUrl;
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}