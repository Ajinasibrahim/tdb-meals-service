package in.tdb.meals.order.service;

import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;
import in.tdb.meals.meal.repository.DailyMealQuotaRepository;
import in.tdb.meals.order.contract.OrderResponse;
import in.tdb.meals.order.model.Order;
import in.tdb.meals.order.model.OrderItem;
import in.tdb.meals.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCancellationService {

    private final OrderRepository orderRepository;
    private final DailyMealQuotaRepository quotaRepository;
    private final Clock appClock;

    @Transactional
    public OrderResponse cancelOrder(UUID orderId) {
        Order order =
                orderRepository
                        .findByIdForUpdate(orderId)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ErrorCode.RESOURCE_NOT_FOUND,
                                                "Order not found",
                                                Map.of("orderId", orderId)));

        boolean transitioned = order.cancel(appClock.instant());
        if (!transitioned) {
            log.info("Order already cancelled (idempotent) orderId={}", orderId);
            return OrderMapper.toResponse(order);
        }

        List<OrderItem> sortedItems =
                order.getItems().stream()
                        .sorted(Comparator.comparing(OrderItem::getMealTypeId))
                        .toList();
        for (OrderItem item : sortedItems) {
            quotaRepository.decrementBookedQty(
                    item.getMealTypeId(), order.getMealDate(), item.getQuantity());
        }

        orderRepository.saveAndFlush(order);
        log.info(
                "Order cancelled orderId={} centreId={} mealDate={}",
                order.getId(),
                order.getCentreId(),
                order.getMealDate());
        return OrderMapper.toResponse(order);
    }
}
