package in.tdb.meals.order.service;

import in.tdb.meals.centre.service.CentreService;
import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;
import in.tdb.meals.meal.model.DailyMealQuota;
import in.tdb.meals.meal.model.MealType;
import in.tdb.meals.meal.repository.DailyMealQuotaRepository;
import in.tdb.meals.meal.repository.MealTypeRepository;
import in.tdb.meals.order.contract.CreateOrderRequest;
import in.tdb.meals.order.contract.OrderItemRequest;
import in.tdb.meals.order.contract.OrderResponse;
import in.tdb.meals.order.model.Order;
import in.tdb.meals.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTransactionExecutor {

    private final CentreService centreService;
    private final MealTypeRepository mealTypeRepository;
    private final DailyMealQuotaRepository quotaRepository;
    private final OrderRepository orderRepository;
    private final Clock appClock;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OrderCreationResult createOrderInTransaction(
            CreateOrderRequest request,
            String normalizedPhone,
            String idempotencyKey,
            String requestHash) {
        Optional<Order> existing = orderRepository.findWithItemsByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return resolveExisting(existing.get(), requestHash);
        }

        centreService.getCentreEntity(request.centreId());

        List<OrderItemRequest> sortedItems =
                request.items().stream()
                        .sorted(Comparator.comparing(OrderItemRequest::mealTypeId))
                        .toList();
        List<UUID> mealTypeIds = sortedItems.stream().map(OrderItemRequest::mealTypeId).toList();

        Map<UUID, MealType> mealTypesById =
                mealTypeRepository.findAllByIdIn(mealTypeIds).stream()
                        .collect(Collectors.toMap(MealType::getId, Function.identity()));

        for (UUID mealTypeId : mealTypeIds) {
            MealType mealType = mealTypesById.get(mealTypeId);
            if (mealType == null) {
                throw new ApiException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Meal type not found",
                        Map.of("mealTypeId", mealTypeId));
            }
            mealType.assertAvailableForCentre(request.centreId());
        }

        // sortedItems is ordered by mealTypeId ascending to avoid multi-item lock deadlocks.
        for (OrderItemRequest item : sortedItems) {
            MealType mealType = mealTypesById.get(item.mealTypeId());
            Integer dailyLimit = mealType.getDailyLimit();
            if (dailyLimit != null) {
                reserveQuota(mealType, request.mealDate(), item.quantity(), dailyLimit);
            }
        }

        Order order =
                Order.create(
                        request.centreId(),
                        request.pilgrimName(),
                        normalizedPhone,
                        request.diningHall(),
                        request.mealDate(),
                        idempotencyKey,
                        requestHash,
                        appClock.instant(),
                        appClock.getZone());

        for (OrderItemRequest item : sortedItems) {
            MealType mealType = mealTypesById.get(item.mealTypeId());
            order.addItem(
                    mealType.getId(), mealType.getName(), mealType.getPrice(), item.quantity());
        }

        Order saved = orderRepository.saveAndFlush(order);
        log.info(
                "Order created orderId={} centreId={} mealDate={} itemCount={} totalAmount={}",
                saved.getId(),
                saved.getCentreId(),
                saved.getMealDate(),
                saved.getItems().size(),
                saved.getTotalAmount());
        return new OrderCreationResult(OrderMapper.toResponse(saved), true);
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public Optional<OrderCreationResult> findExistingByIdempotencyKey(
            String idempotencyKey, String requestHash) {
        return orderRepository
                .findWithItemsByIdempotencyKey(idempotencyKey)
                .map(existing -> resolveExisting(existing, requestHash));
    }

    private OrderCreationResult resolveExisting(Order existing, String requestHash) {
        if (!existing.getRequestHash().equals(requestHash)) {
            throw new ApiException(
                    ErrorCode.IDEMPOTENCY_KEY_REUSED,
                    ErrorCode.IDEMPOTENCY_KEY_REUSED.getDefaultMessage());
        }
        log.info("Idempotent order replay orderId={}", existing.getId());
        OrderResponse response = OrderMapper.toResponse(existing);
        return new OrderCreationResult(response, false);
    }

    private void reserveQuota(MealType mealType, LocalDate mealDate, int quantity, int dailyLimit) {
        int updated =
                quotaRepository.incrementIfWithinLimit(
                        mealType.getId(), mealDate, quantity, dailyLimit);
        if (updated == 1) {
            return;
        }

        DailyMealQuota quota =
                quotaRepository
                        .findByMealTypeAndDateForUpdate(mealType.getId(), mealDate)
                        .orElse(null);
        if (quota == null) {
            DailyMealQuota created = DailyMealQuota.createEmpty(mealType.getId(), mealDate);
            created.reserve(quantity, dailyLimit, mealType.getName());
            try {
                quotaRepository.saveAndFlush(created);
            } catch (DataIntegrityViolationException ex) {
                throw new QuotaRowRaceException(ex);
            }
            return;
        }

        // Throws DAILY_LIMIT_EXCEEDED with exact remaining count when full without mutating the
        // managed entity; if room appeared concurrently right after the UPDATE above, retry.
        if (quota.getBookedQty() + quantity > dailyLimit) {
            quota.reserve(quantity, dailyLimit, mealType.getName());
        }
        throw new QuotaRowRaceException(
                new IllegalStateException("Quota row appeared concurrently during reservation"));
    }

    public record OrderCreationResult(OrderResponse order, boolean created) {}

    public static class QuotaRowRaceException extends RuntimeException {
        public QuotaRowRaceException(Throwable cause) {
            super("Daily quota row was created concurrently", cause);
        }
    }
}
