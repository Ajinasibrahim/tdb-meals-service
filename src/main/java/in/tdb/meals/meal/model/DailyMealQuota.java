package in.tdb.meals.meal.model;

import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "daily_meal_quotas")
@IdClass(DailyMealQuotaId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyMealQuota {

    @Id
    @Column(name = "meal_type_id", nullable = false, updatable = false)
    private UUID mealTypeId;

    @Id
    @Column(name = "meal_date", nullable = false, updatable = false)
    private LocalDate mealDate;

    @Column(name = "booked_qty", nullable = false)
    private int bookedQty;

    private DailyMealQuota(UUID mealTypeId, LocalDate mealDate, int bookedQty) {
        this.mealTypeId = mealTypeId;
        this.mealDate = mealDate;
        this.bookedQty = bookedQty;
    }

    public static DailyMealQuota createEmpty(UUID mealTypeId, LocalDate mealDate) {
        return new DailyMealQuota(
                Objects.requireNonNull(mealTypeId, "mealTypeId must not be null"),
                Objects.requireNonNull(mealDate, "mealDate must not be null"),
                0);
    }

    public void reserve(int quantity, int dailyLimit, String mealTypeName) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity to reserve must be positive");
        }
        int remaining = Math.max(0, dailyLimit - this.bookedQty);
        if (this.bookedQty + quantity > dailyLimit) {
            throw new ApiException(
                    ErrorCode.DAILY_LIMIT_EXCEEDED,
                    "Daily limit exceeded for " + mealTypeName,
                    Map.of(
                            "mealTypeId", mealTypeId,
                            "mealDate", mealDate,
                            "dailyLimit", dailyLimit,
                            "remaining", remaining,
                            "requested", quantity));
        }
        this.bookedQty += quantity;
    }

    public void release(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity to release must be positive");
        }
        this.bookedQty = Math.max(0, this.bookedQty - quantity);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DailyMealQuota other)) {
            return false;
        }
        return Objects.equals(mealTypeId, other.mealTypeId)
                && Objects.equals(mealDate, other.mealDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mealTypeId, mealDate);
    }
}
