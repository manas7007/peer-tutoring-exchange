package edu.sst.peertutoringexchange.exception;

import edu.sst.peertutoringexchange.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String VALIDATION_FAILED = "Validation failed";

    @ExceptionHandler(TutorProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTutorProfileNotFound(
            TutorProfileNotFoundException exception, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(TutoringOfferNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTutoringOfferNotFound(
            TutoringOfferNotFoundException exception, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateTutorProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateTutorProfileEmail(
            DuplicateTutorProfileEmailException exception, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException exception, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, exception.getMessage(), request, Map.of());
    }

    /** Raised for an invalid body on routes without other validated parameters (POST). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        addFieldErrors(errors, exception.getFieldErrors());
        return respond(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    /**
     * Raised for invalid path variables and query parameters. On PUT and PATCH, Spring validates the ID
     * and the body together, so invalid body fields are reported here as well.
     */
    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(Exception exception, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        if (exception instanceof HandlerMethodValidationException invalid) {
            for (ParameterValidationResult result : invalid.getParameterValidationResults()) {
                if (result instanceof ParameterErrors body) {
                    addFieldErrors(errors, body.getFieldErrors());
                } else {
                    for (MessageSourceResolvable error : result.getResolvableErrors()) {
                        addError(errors, result.getMethodParameter().getParameterName(), error.getDefaultMessage());
                    }
                }
            }
        } else if (exception instanceof ConstraintViolationException invalid) {
            invalid.getConstraintViolations().forEach(violation -> {
                String path = violation.getPropertyPath().toString();
                addError(errors, path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
            });
        }
        return respond(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, request, errors);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception exception, HttpServletRequest request) {
        if (exception instanceof MethodArgumentTypeMismatchException mismatch) {
            return respond(HttpStatus.BAD_REQUEST, "Invalid parameter type", request,
                    Map.of(mismatch.getName(), "has an invalid value"));
        }
        if (exception instanceof MissingServletRequestParameterException missing) {
            return respond(HttpStatus.BAD_REQUEST, "Missing required parameter", request,
                    Map.of(missing.getParameterName(), "is required"));
        }
        return respond(HttpStatus.BAD_REQUEST, "Request body is missing or malformed", request,
                wronglyTypedField(exception.getCause()));
    }

    /** Keeps the status and headers, such as Allow, that Spring chose for its own HTTP errors. */
    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> handleFrameworkError(Exception exception, HttpServletRequest request) {
        var error = (org.springframework.web.ErrorResponse) exception;
        HttpStatusCode status = error.getStatusCode();
        HttpStatus known = HttpStatus.resolve(status.value());
        String message = known == null ? "Request failed" : known.getReasonPhrase();
        return respond(status, message, request, Map.of(), error.getHeaders());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception exception, HttpServletRequest request) {
        log.error("Unexpected error for {} {}", request.getMethod(), request.getRequestURI(), exception);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    private static ResponseEntity<ErrorResponse> respond(
            HttpStatusCode status, String message, HttpServletRequest request, Map<String, String> errors) {
        return respond(status, message, request, errors, HttpHeaders.EMPTY);
    }

    /** The explicit content type sends the error as JSON even if the client asked for another format. */
    private static ResponseEntity<ErrorResponse> respond(HttpStatusCode status, String message,
            HttpServletRequest request, Map<String, String> errors, HttpHeaders headers) {
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
    }

    private static void addFieldErrors(Map<String, String> errors, List<FieldError> fieldErrors) {
        fieldErrors.forEach(error -> addError(errors, error.getField(), error.getDefaultMessage()));
    }

    /** One field can break several rules. The order is fixed so equal requests get equal responses. */
    private static void addError(Map<String, String> errors, String name, String message) {
        errors.merge(name, message, (a, b) -> a.compareTo(b) <= 0 ? a + "; " + b : b + "; " + a);
    }

    /** Names the field when the JSON is well formed but a value has the wrong type. */
    private static Map<String, String> wronglyTypedField(Throwable cause) {
        if (cause instanceof JacksonException json && !json.getPath().isEmpty()) {
            String field = json.getPath().get(0).getPropertyName();
            if (field != null) {
                return Map.of(field, "has an invalid value");
            }
        }
        return Map.of();
    }
}
