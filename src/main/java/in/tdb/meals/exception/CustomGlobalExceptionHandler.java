package in.tdb.meals.exception;

import in.tdb.meals.common.RequestIdFilter;

import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import lombok.extern.slf4j.Slf4j;

import org.slf4j.MDC;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class CustomGlobalExceptionHandler {

    private static final String RETRY_AFTER_SECONDS = "2";

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException ex) {
        HttpStatus status = ex.getErrorCode().getStatus();
        return buildError(status, ex.getErrorCode().name(), ex.getMessage(), ex.getDetails());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {
        Map<String, Object> fieldErrors = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(err.getField(), err.getDefaultMessage());
        }
        return buildError(
                ErrorCode.VALIDATION_FAILED.getStatus(),
                ErrorCode.VALIDATION_FAILED.name(),
                ErrorCode.VALIDATION_FAILED.getDefaultMessage(),
                fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, Object> violations = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            violations.put(violation.getPropertyPath().toString(), violation.getMessage());
        }
        return buildError(
                ErrorCode.VALIDATION_FAILED.getStatus(),
                ErrorCode.VALIDATION_FAILED.name(),
                ErrorCode.VALIDATION_FAILED.getDefaultMessage(),
                violations);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex) {
        log.debug("Malformed request body [requestId={}]", currentRequestId(), ex);
        return buildError(
                ErrorCode.BAD_REQUEST.getStatus(),
                ErrorCode.BAD_REQUEST.name(),
                "Malformed JSON request body",
                Map.of());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiError> handleMissingRequestHeader(MissingRequestHeaderException ex) {
        return buildError(
                ErrorCode.BAD_REQUEST.getStatus(),
                ErrorCode.BAD_REQUEST.name(),
                "Missing required header: " + ex.getHeaderName(),
                Map.of("header", ex.getHeaderName()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingRequestParameter(
            MissingServletRequestParameterException ex) {
        return buildError(
                ErrorCode.BAD_REQUEST.getStatus(),
                ErrorCode.BAD_REQUEST.name(),
                "Missing required query parameter: " + ex.getParameterName(),
                Map.of("parameter", ex.getParameterName()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return buildError(
                ErrorCode.BAD_REQUEST.getStatus(),
                ErrorCode.BAD_REQUEST.name(),
                "Invalid value for parameter: " + ex.getName(),
                Map.of("parameter", ex.getName()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResourceFound(NoResourceFoundException ex) {
        return buildError(
                ErrorCode.RESOURCE_NOT_FOUND.getStatus(),
                ErrorCode.RESOURCE_NOT_FOUND.name(),
                "Endpoint not found",
                Map.of());
    }

    @ExceptionHandler({
        LockTimeoutException.class,
        PessimisticLockException.class,
        CannotAcquireLockException.class,
        PessimisticLockingFailureException.class,
        DataAccessResourceFailureException.class
    })
    public ResponseEntity<ApiError> handleTransientDatabaseFailure(Exception ex) {
        log.warn("Transient database failure [requestId={}]", currentRequestId(), ex);
        ApiError body =
                new ApiError(
                        ErrorCode.SERVICE_UNAVAILABLE.getStatus().value(),
                        ErrorCode.SERVICE_UNAVAILABLE.name(),
                        ErrorCode.SERVICE_UNAVAILABLE.getDefaultMessage(),
                        Map.of(),
                        currentRequestId());
        return ResponseEntity.status(ErrorCode.SERVICE_UNAVAILABLE.getStatus())
                .header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
                .body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpectedException(Exception ex) {
        log.error("Unhandled exception [requestId={}]", currentRequestId(), ex);
        return buildError(
                ErrorCode.INTERNAL_ERROR.getStatus(),
                ErrorCode.INTERNAL_ERROR.name(),
                ErrorCode.INTERNAL_ERROR.getDefaultMessage(),
                Map.of());
    }

    private ResponseEntity<ApiError> buildError(
            HttpStatus status, String code, String message, Map<String, Object> details) {
        ApiError body = new ApiError(status.value(), code, message, details, currentRequestId());
        return ResponseEntity.status(status).body(body);
    }

    private String currentRequestId() {
        return MDC.get(RequestIdFilter.MDC_KEY);
    }
}
