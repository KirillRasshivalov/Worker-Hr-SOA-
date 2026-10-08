package itmo.soa.worker.exception;

import itmo.soa.workerhr.model.error.FieldViolation;
import itmo.soa.workerhr.model.error.ValidationError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.List;

@Provider
public class ConstraintViolationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Override
    public Response toResponse(ConstraintViolationException exception) {
        List<FieldViolation> violations = exception.getConstraintViolations().stream()
                .map(this::toViolation)
                .toList();

        ValidationError body = new ValidationError(
                422,
                "BODY_VALIDATION_FAILED",
                "Ошибка валидации тела запроса",
                violations
        );
        return Response.status(422)
                .type(MediaType.APPLICATION_XML)
                .entity(body)
                .build();
    }

    private FieldViolation toViolation(ConstraintViolation<?> violation) {
        return new FieldViolation(violation.getPropertyPath().toString(), violation.getMessage());
    }
}
