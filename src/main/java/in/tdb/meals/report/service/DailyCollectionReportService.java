package in.tdb.meals.report.service;

import in.tdb.meals.centre.service.CentreService;
import in.tdb.meals.order.model.OrderStatus;
import in.tdb.meals.order.repository.OrderRepository;
import in.tdb.meals.order.repository.OrderRepository.MealCollectionAggregation;
import in.tdb.meals.report.contract.DailyCollectionReportResponse;
import in.tdb.meals.report.contract.MealCollectionItemResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DailyCollectionReportService {

    private final CentreService centreService;
    private final OrderRepository orderRepository;
    private final Clock appClock;

    @Transactional(readOnly = true)
    public DailyCollectionReportResponse getDailyCollectionReport(UUID centreId, LocalDate date) {
        centreService.getCentreEntity(centreId);

        long orderCount =
                orderRepository.countByCentreIdAndPlacedDateIstAndStatus(
                        centreId, date, OrderStatus.CONFIRMED);

        List<MealCollectionAggregation> rows =
                orderRepository.aggregateCollectionByCentreAndDate(
                        centreId, date, OrderStatus.CONFIRMED);

        List<MealCollectionItemResponse> mealTypes =
                rows.stream().map(this::toItemResponse).toList();

        BigDecimal totalAmount =
                mealTypes.stream()
                        .map(MealCollectionItemResponse::totalAmount)
                        .reduce(
                                BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY),
                                BigDecimal::add)
                        .setScale(2, RoundingMode.UNNECESSARY);

        return new DailyCollectionReportResponse(
                centreId, date, appClock.getZone().getId(), orderCount, totalAmount, mealTypes);
    }

    private MealCollectionItemResponse toItemResponse(MealCollectionAggregation row) {
        BigDecimal amount =
                row.getTotalAmount() == null
                        ? BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY)
                        : row.getTotalAmount().setScale(2, RoundingMode.UNNECESSARY);
        long qty = row.getTotalQuantity() == null ? 0L : row.getTotalQuantity();
        return new MealCollectionItemResponse(
                row.getMealTypeId(), row.getMealTypeName(), qty, amount);
    }
}
