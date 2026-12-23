package in.tdb.meals.order.contract;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        UUID mealTypeId,
        String mealTypeName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal) {}
