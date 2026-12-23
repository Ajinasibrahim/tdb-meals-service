package in.tdb.meals.meal.repository;

import in.tdb.meals.meal.model.DailyMealQuota;
import in.tdb.meals.meal.model.DailyMealQuotaId;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface DailyMealQuotaRepository extends JpaRepository<DailyMealQuota, DailyMealQuotaId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query(
            """
            SELECT q FROM DailyMealQuota q
            WHERE q.mealTypeId = :mealTypeId AND q.mealDate = :mealDate
            """)
    Optional<DailyMealQuota> findByMealTypeAndDateForUpdate(
            @Param("mealTypeId") UUID mealTypeId, @Param("mealDate") LocalDate mealDate);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query(
            """
            UPDATE DailyMealQuota q
            SET q.bookedQty = q.bookedQty + :quantity
            WHERE q.mealTypeId = :mealTypeId
              AND q.mealDate = :mealDate
              AND q.bookedQty + :quantity <= :dailyLimit
            """)
    int incrementIfWithinLimit(
            @Param("mealTypeId") UUID mealTypeId,
            @Param("mealDate") LocalDate mealDate,
            @Param("quantity") int quantity,
            @Param("dailyLimit") int dailyLimit);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query(
            """
            UPDATE DailyMealQuota q
            SET q.bookedQty = CASE
                WHEN q.bookedQty >= :quantity THEN q.bookedQty - :quantity
                ELSE 0
            END
            WHERE q.mealTypeId = :mealTypeId
              AND q.mealDate = :mealDate
            """)
    int decrementBookedQty(
            @Param("mealTypeId") UUID mealTypeId,
            @Param("mealDate") LocalDate mealDate,
            @Param("quantity") int quantity);
}
