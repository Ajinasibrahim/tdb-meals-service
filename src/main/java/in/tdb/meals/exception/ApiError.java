package in.tdb.meals.exception;

import java.util.Map;

public record ApiError(
        int status, String code, String message, Map<String, Object> details, String requestId) {}
