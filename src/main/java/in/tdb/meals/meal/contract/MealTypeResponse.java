package in.tdb.meals.meal.contract;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MealTypeResponse(
        UUID id,
        UUID centreId,
        String name,
        BigDecimal price,
        boolean active,
        Integer dailyLimit,
        Instant createdAt) {}
