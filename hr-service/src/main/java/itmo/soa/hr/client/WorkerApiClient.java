package itmo.soa.hr.client;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import itmo.soa.hr.exception.UpstreamBadGatewayException;
import itmo.soa.hr.exception.UpstreamUnavailableException;
import itmo.soa.hr.exception.WorkerNotFoundException;
import itmo.soa.workerhr.model.Worker;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Optional;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

@Component
public class WorkerApiClient {

    private final ConsulDiscoveryClient discovery;
    private final XmlMapper xmlMapper;
    private final HttpClient httpClient;

    public WorkerApiClient(ConsulDiscoveryClient discovery) {
        this.discovery = discovery;
        this.xmlMapper = new XmlMapper();
        this.xmlMapper.registerModule(new JavaTimeModule());
        this.xmlMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.xmlMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        this.httpClient = insecureLocalHttpsClient();
    }

    public Optional<Worker> findWorker(long id) {
        String baseUrl = discovery.nextWorkerBaseUrl();
        try {
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(baseUrl + "/workers/" + id))
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/xml")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            return readWorkerResponse(response, false);
        } catch (IOException ex) {
            throw new UpstreamUnavailableException(
                    "worker-service временно недоступен: " + baseUrl, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new UpstreamUnavailableException("Вызов worker-service прерван", ex);
        }
    }

    public Worker updateWorker(long id, Worker worker) {
        String baseUrl = discovery.nextWorkerBaseUrl();
        try {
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

            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(baseUrl + "/workers/" + id))
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/xml")
                    .header("Content-Type", "application/xml")
                    .PUT(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            return readWorkerResponse(response, true)
                    .orElseThrow(() -> new WorkerNotFoundException(id));
        } catch (IOException ex) {
            throw new UpstreamUnavailableException(
                    "worker-service временно недоступен: " + baseUrl, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new UpstreamUnavailableException("Вызов worker-service прерван", ex);
        }
    }

    private Optional<Worker> readWorkerResponse(HttpResponse<String> response, boolean put) {
        int status = response.statusCode();
        String body = response.body() == null ? "" : response.body();
        if (status == 200 || status == 201) {
            if (body.isBlank()) {
                return Optional.empty();
            }
            try {
                return Optional.of(xmlMapper.readValue(body, Worker.class));
            } catch (IOException ex) {
                throw new UpstreamBadGatewayException(
                        "worker-service вернул невалидный XML", status, body);
            }
        }
        if (status == 404) {
            return Optional.empty();
        }
        if (status == 503 || status == 504) {
            throw new UpstreamUnavailableException(
                    "worker-service временно недоступен (HTTP " + status + ")");
        }
        throw new UpstreamBadGatewayException(
                put
                        ? "Ошибка при обновлении Worker в worker-service"
                        : "Ошибка при получении Worker из worker-service",
                status,
                body
        );
    }

    private static HttpClient insecureLocalHttpsClient() {
        try {
            TrustManager[] trustAll = {new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                public void checkClientTrusted(X509Certificate[] chain, String authType) { }
                public void checkServerTrusted(X509Certificate[] chain, String authType) { }
            }};
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trustAll, new SecureRandom());
            SSLParameters parameters = new SSLParameters();
            parameters.setEndpointIdentificationAlgorithm("");
            return HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .sslContext(context)
                    .sslParameters(parameters)
                    .build();
        } catch (Exception ex) {
            throw new IllegalStateException("Не удалось настроить HTTPS-клиент", ex);
        }
    }
}
