package in.tdb.meals.centre.repository;

import in.tdb.meals.centre.model.Centre;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CentreRepository extends JpaRepository<Centre, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    List<Centre> findAllByOrderByNameAscIdAsc();
}
