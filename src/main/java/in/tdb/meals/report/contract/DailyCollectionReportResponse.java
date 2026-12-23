package in.tdb.meals.report.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DailyCollectionReportResponse(
        UUID centreId,
        LocalDate date,
        String timezone,
        long orderCount,
        BigDecimal totalAmount,
        List<MealCollectionItemResponse> mealTypes) {}
