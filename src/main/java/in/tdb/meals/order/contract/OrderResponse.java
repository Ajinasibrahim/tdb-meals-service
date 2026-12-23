package in.tdb.meals.order.contract;

import in.tdb.meals.order.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        UUID centreId,
        String pilgrimName,
        String pilgrimPhone,
        String diningHall,
        LocalDate mealDate,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant placedAt,
        LocalDate placedDateIst,
        Instant cancelledAt,
        List<OrderItemResponse> items) {}
