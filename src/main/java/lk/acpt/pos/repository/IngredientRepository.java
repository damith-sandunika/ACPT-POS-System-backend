package lk.acpt.pos.repository;

import lk.acpt.pos.entity.Ingredient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("""
            SELECT i FROM Ingredient i
            WHERE (:active IS NULL OR i.active = :active)
              AND (:search IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY i.name ASC
            """)
    List<Ingredient> search(@Param("search") String search, @Param("active") Boolean active);

    @Query("""
            SELECT i FROM Ingredient i
            WHERE i.active = true AND i.currentStock <= i.reorderLevel
            ORDER BY (i.reorderLevel - i.currentStock) DESC, i.name ASC
            """)
    List<Ingredient> findLowStockActiveIngredients();

    @Query("""
            SELECT COUNT(i) FROM Ingredient i
            WHERE i.active = true AND i.currentStock <= i.reorderLevel
            """)
    long countLowStockActiveIngredients();
}
