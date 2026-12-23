package in.tdb.meals.order.service;

import in.tdb.meals.common.PhoneNormalizer;
import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;
import in.tdb.meals.order.contract.CreateOrderRequest;
import in.tdb.meals.order.contract.OrderItemRequest;
import in.tdb.meals.order.contract.OrderResponse;
import in.tdb.meals.order.model.Order;
import in.tdb.meals.order.repository.OrderRepository;
import in.tdb.meals.order.service.OrderTransactionExecutor.OrderCreationResult;
import in.tdb.meals.order.service.OrderTransactionExecutor.QuotaRowRaceException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final int MAX_QUOTA_ROW_RETRIES = 10;

    private final OrderTransactionExecutor transactionExecutor;
    private final OrderRepository orderRepository;
    private final Clock appClock;

    @Value("${app.orders.max-days-ahead:30}")
    private int maxDaysAhead;

    public OrderCreationResult createOrder(CreateOrderRequest request, String rawIdempotencyKey) {
        String idempotencyKey = validateIdempotencyKey(rawIdempotencyKey);
        String normalizedPhone = PhoneNormalizer.normalizeIndianMobile(request.pilgrimPhone());
        validateMealDate(request.mealDate());
        validateDistinctMealTypes(request);

        String requestHash = OrderRequestHasher.sha256(request, normalizedPhone);

        for (int attempt = 1; attempt <= MAX_QUOTA_ROW_RETRIES; attempt++) {
            try {
                return transactionExecutor.createOrderInTransaction(
                        request, normalizedPhone, idempotencyKey, requestHash);
            } catch (QuotaRowRaceException ex) {
                log.debug(
                        "Retrying order creation after concurrent quota row insert (attempt={})",
                        attempt);
                if (attempt == MAX_QUOTA_ROW_RETRIES) {
                    throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE);
                }
            } catch (DataIntegrityViolationException ex) {
                log.debug("Order insert hit integrity constraint; checking idempotency key");
                return transactionExecutor
                        .findExistingByIdempotencyKey(idempotencyKey, requestHash)
                        .orElseThrow(() -> ex);
            }
        }
        throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId) {
        Order order =
                orderRepository
                        .findWithItemsById(orderId)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ErrorCode.RESOURCE_NOT_FOUND,
                                                "Order not found",
                                                Map.of("orderId", orderId)));
        return OrderMapper.toResponse(order);
    }

    private String validateIdempotencyKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            throw new ApiException(
                    ErrorCode.BAD_REQUEST,
                    "Idempotency-Key header must not be blank",
                    Map.of("header", "Idempotency-Key"));
        }
        String trimmed = rawKey.trim();
        if (trimmed.length() > 128) {
            throw new ApiException(
                    ErrorCode.BAD_REQUEST,
                    "Idempotency-Key header must be at most 128 characters",
                    Map.of("header", "Idempotency-Key"));
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c < 0x21 || c > 0x7E) {
                throw new ApiException(
                        ErrorCode.BAD_REQUEST,
                        "Idempotency-Key header must contain only printable ASCII characters"
                                + " without spaces",
                        Map.of("header", "Idempotency-Key"));
            }
        }
        return trimmed;
    }

    private void validateMealDate(LocalDate mealDate) {
        LocalDate today = LocalDate.now(appClock);
        LocalDate maxAllowed = today.plusDays(maxDaysAhead);
        if (mealDate.isBefore(today) || mealDate.isAfter(maxAllowed)) {
            throw new ApiException(
                    ErrorCode.MEAL_DATE_OUT_OF_RANGE,
                    "Meal date must be between " + today + " and " + maxAllowed,
                    Map.of("mealDate", mealDate, "minDate", today, "maxDate", maxAllowed));
        }
    }

    private void validateDistinctMealTypes(CreateOrderRequest request) {
        Set<UUID> seen = new HashSet<>();
        for (OrderItemRequest item : request.items()) {
            if (!seen.add(item.mealTypeId())) {
                throw new ApiException(
                        ErrorCode.BAD_REQUEST,
                        "Duplicate meal type in order items",
                        Map.of("mealTypeId", item.mealTypeId()));
            }
        }
    }
}
