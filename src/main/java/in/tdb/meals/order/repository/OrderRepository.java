package in.tdb.meals.order.repository;

import in.tdb.meals.order.model.Order;
import in.tdb.meals.order.model.OrderStatus;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsById(UUID id);

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsByIdempotencyKey(String idempotencyKey);

    @Query(
            value =
                    """
                    SELECT o.id FROM Order o
                    WHERE o.centreId = :centreId
                      AND (:mealDate IS NULL OR o.mealDate = :mealDate)
                      AND (:status IS NULL OR o.status = :status)
                      AND (:phone IS NULL OR o.pilgrimPhone = :phone)
                    ORDER BY o.placedAt DESC, o.id DESC
                    """,
            countQuery =
                    """
                    SELECT COUNT(o.id) FROM Order o
                    WHERE o.centreId = :centreId
                      AND (:mealDate IS NULL OR o.mealDate = :mealDate)
                      AND (:status IS NULL OR o.status = :status)
                      AND (:phone IS NULL OR o.pilgrimPhone = :phone)
                    """)
    Page<UUID> findIdsByFilters(
            @Param("centreId") UUID centreId,
            @Param("mealDate") LocalDate mealDate,
            @Param("status") OrderStatus status,
            @Param("phone") String phone,
            Pageable pageable);

    @EntityGraph(attributePaths = "items")
    List<Order> findWithItemsByIdIn(Collection<UUID> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") UUID id);

    @Query(
            """
            SELECT COUNT(o.id) FROM Order o
            WHERE o.centreId = :centreId
              AND o.placedDateIst = :reportDate
              AND o.status = :status
            """)
    long countByCentreIdAndPlacedDateIstAndStatus(
            @Param("centreId") UUID centreId,
            @Param("reportDate") LocalDate reportDate,
            @Param("status") OrderStatus status);

    @Query(
            """
            SELECT i.mealTypeId AS mealTypeId,
                   i.mealTypeName AS mealTypeName,
                   SUM(i.quantity) AS totalQuantity,
                   SUM(i.lineTotal) AS totalAmount
            FROM OrderItem i
            JOIN i.order o
            WHERE o.centreId = :centreId
              AND o.placedDateIst = :reportDate
              AND o.status = :status
            GROUP BY i.mealTypeId, i.mealTypeName
            ORDER BY i.mealTypeName ASC, i.mealTypeId ASC
            """)
    List<MealCollectionAggregation> aggregateCollectionByCentreAndDate(
            @Param("centreId") UUID centreId,
            @Param("reportDate") LocalDate reportDate,
            @Param("status") OrderStatus status);

    interface MealCollectionAggregation {
        UUID getMealTypeId();

        String getMealTypeName();

        Long getTotalQuantity();

        BigDecimal getTotalAmount();
    }
}
