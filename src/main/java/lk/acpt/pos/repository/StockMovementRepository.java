package lk.acpt.pos.repository;

import lk.acpt.pos.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @Query("""
            SELECT sm FROM StockMovement sm
            JOIN FETCH sm.user
            WHERE sm.ingredient.id = :ingredientId
              AND (:from IS NULL OR sm.createdAt >= :from)
              AND (:to IS NULL OR sm.createdAt <= :to)
            ORDER BY sm.createdAt DESC, sm.id DESC
            """)
    List<StockMovement> findByIngredientIdAndDateRange(
            @Param("ingredientId") Long ingredientId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
