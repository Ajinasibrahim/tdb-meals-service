package in.tdb.meals.order.repository;

import in.tdb.meals.order.model.Order;
import in.tdb.meals.order.model.OrderStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}
