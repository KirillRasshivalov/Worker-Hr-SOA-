package itmo.soa.hr.exception;

import itmo.soa.workerhr.model.error.BadGatewayError;
import itmo.soa.workerhr.model.error.BadRequestError;
import itmo.soa.workerhr.model.error.ConflictError;
import itmo.soa.workerhr.model.error.InternalServerError;
import itmo.soa.workerhr.model.error.NotFoundError;
import itmo.soa.workerhr.model.error.ServiceUnavailableError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BadRequestException.class)
    ResponseEntity<BadRequestError> badRequest(BadRequestException ex) {
        return xml(HttpStatus.BAD_REQUEST, new BadRequestError(
                400, ex.getErrorCode(), ex.getMessage(), ex.getParameter(), ex.getReason()));
    }

    @ExceptionHandler(WorkerNotFoundException.class)
    ResponseEntity<NotFoundError> notFound(WorkerNotFoundException ex) {
        return xml(HttpStatus.NOT_FOUND, new NotFoundError(
                404, "WORKER_NOT_FOUND", ex.getMessage(), "worker",
                Long.toString(ex.getWorkerId())));
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ConflictError> conflict(ConflictException ex) {
        return xml(HttpStatus.CONFLICT, new ConflictError(
                409, "STATE_CONFLICT", ex.getMessage(), ex.getConflict()));
    }

    @ExceptionHandler(UpstreamUnavailableException.class)
    ResponseEntity<ServiceUnavailableError> unavailable(UpstreamUnavailableException ex) {
        return xml(HttpStatus.SERVICE_UNAVAILABLE, new ServiceUnavailableError(
                503, "WORKER_SERVICE_UNAVAILABLE", ex.getMessage(), "worker-service"));
    }

    @ExceptionHandler(UpstreamBadGatewayException.class)
    ResponseEntity<BadGatewayError> badGateway(UpstreamBadGatewayException ex) {
        return xml(HttpStatus.BAD_GATEWAY, new BadGatewayError(
                502, "UPSTREAM_ERROR", ex.getMessage(), "worker-service",
                ex.getUpstreamStatus(), ex.getUpstreamBody()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<InternalServerError> generic(Exception ex) {
        log.error("Необработанная ошибка HR", ex);
        return xml(HttpStatus.INTERNAL_SERVER_ERROR, new InternalServerError(
                500, "INTERNAL_ERROR", "Внутренняя ошибка сервиса"));
    }

    private static <T> ResponseEntity<T> xml(HttpStatus status, T body) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_XML)
                .body(body);
    }
}
