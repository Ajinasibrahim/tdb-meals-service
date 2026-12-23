package in.tdb.meals.meal.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

class DailyMealQuotaEntityTest {

    @Test
    void reserve_withinLimit_incrementsBookedQty() {
        // arrange
        DailyMealQuota quota =
                DailyMealQuota.createEmpty(UUID.randomUUID(), LocalDate.of(2026, 4, 10));

        // act
        quota.reserve(4, 5, "Veg Lunch Thali");
        quota.reserve(1, 5, "Veg Lunch Thali");

        // assert
        assertThat(quota.getBookedQty()).isEqualTo(5);
    }

    @Test
    void reserve_exceedingLimit_throwsDailyLimitExceededWithoutMutatingQty() {
        // arrange
        DailyMealQuota quota =
                DailyMealQuota.createEmpty(UUID.randomUUID(), LocalDate.of(2026, 4, 10));
        quota.reserve(4, 5, "Veg Lunch Thali");

        // act / assert
        assertThatThrownBy(() -> quota.reserve(2, 5, "Veg Lunch Thali"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.DAILY_LIMIT_EXCEEDED);
        assertThat(quota.getBookedQty()).isEqualTo(4);
    }

    @Test
    void release_moreThanBooked_clampsToZero() {
        // arrange
        DailyMealQuota quota =
                DailyMealQuota.createEmpty(UUID.randomUUID(), LocalDate.of(2026, 4, 10));
        quota.reserve(2, 5, "Breakfast");

        // act
        quota.release(5);

        // assert
        assertThat(quota.getBookedQty()).isZero();
    }
}
