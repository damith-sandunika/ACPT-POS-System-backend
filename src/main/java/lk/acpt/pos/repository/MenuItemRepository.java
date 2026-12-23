package lk.acpt.pos.repository;

import lk.acpt.pos.entity.MenuItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    Optional<MenuItem> findByCodeIgnoreCase(String code);

    long countByCategoryId(Long categoryId);

    @EntityGraph(attributePaths = {"category", "recipeItems", "recipeItems.ingredient"})
    @Query("SELECT m FROM MenuItem m WHERE m.id = :id")
    Optional<MenuItem> findByIdWithDetails(@Param("id") Long id);

    @EntityGraph(attributePaths = {"category", "recipeItems", "recipeItems.ingredient"})
    @Query("""
            SELECT DISTINCT m FROM MenuItem m
            WHERE (:categoryId IS NULL OR m.category.id = :categoryId)
              AND (:active IS NULL OR m.active = :active)
              AND (:search IS NULL
                   OR LOWER(m.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(m.code) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY m.category.displayOrder ASC, m.name ASC
            """)
    List<MenuItem> searchWithDetails(
            @Param("categoryId") Long categoryId,
            @Param("search") String search,
            @Param("active") Boolean active
    );

    @EntityGraph(attributePaths = {"category"})
    @Query("""
            SELECT DISTINCT m FROM MenuItem m
            JOIN m.recipeItems r
            WHERE m.active = true AND r.ingredient.id IN :ingredientIds
            ORDER BY m.name ASC
            """)
    List<MenuItem> findActiveByIngredientIds(@Param("ingredientIds") Collection<Long> ingredientIds);
}
