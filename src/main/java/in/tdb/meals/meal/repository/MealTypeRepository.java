package in.tdb.meals.meal.repository;

import in.tdb.meals.meal.model.MealType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MealTypeRepository extends JpaRepository<MealType, UUID> {

    boolean existsByCentreIdAndNameIgnoreCase(UUID centreId, String name);

    boolean existsByCentreIdAndNameIgnoreCaseAndIdNot(UUID centreId, String name, UUID id);

    Optional<MealType> findByIdAndCentreId(UUID id, UUID centreId);

    List<MealType> findAllByCentreIdOrderByNameAscIdAsc(UUID centreId);

    List<MealType> findAllByCentreIdAndActiveOrderByNameAscIdAsc(UUID centreId, boolean active);

    List<MealType> findAllByIdIn(Collection<UUID> ids);
}
