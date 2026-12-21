package lk.acpt.pos.repository;

import lk.acpt.pos.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<Category> findAllByOrderByDisplayOrderAscNameAsc();

    List<Category> findByActiveOrderByDisplayOrderAscNameAsc(boolean active);
}
