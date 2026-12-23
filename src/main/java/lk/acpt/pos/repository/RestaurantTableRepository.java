package lk.acpt.pos.repository;

import lk.acpt.pos.entity.RestaurantTable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<RestaurantTable> findAllByOrderByDisplayOrderAscNameAsc();

    List<RestaurantTable> findByActiveOrderByDisplayOrderAscNameAsc(boolean active);
}
