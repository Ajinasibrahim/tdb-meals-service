package in.tdb.meals.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "Invalid request"),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Request validation failed"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found"),
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT, "Resource already exists"),
    DAILY_LIMIT_EXCEEDED(
            HttpStatus.CONFLICT, "Order exceeds the remaining daily limit for a meal type"),
    MEAL_TYPE_INACTIVE(HttpStatus.UNPROCESSABLE_ENTITY, "Meal type is not active"),
    MEAL_TYPE_CENTRE_MISMATCH(
            HttpStatus.UNPROCESSABLE_ENTITY, "Meal type does not belong to the requested centre"),
    IDEMPOTENCY_KEY_REUSED(
            HttpStatus.UNPROCESSABLE_ENTITY,
            "Idempotency-Key was already used with a different request payload"),
    MEAL_DATE_OUT_OF_RANGE(
            HttpStatus.UNPROCESSABLE_ENTITY, "Meal date is outside the allowed booking window"),
    SERVICE_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE, "Service is temporarily unavailable, please retry"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
