package lk.acpt.pos.repository;

import lk.acpt.pos.entity.CashierShift;
import lk.acpt.pos.enums.ShiftStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CashierShiftRepository extends JpaRepository<CashierShift, Long> {

    boolean existsByUserIdAndStatus(Long userId, ShiftStatus status);

    @EntityGraph(attributePaths = {"user", "movements"})
    Optional<CashierShift> findFirstByUserIdAndStatusOrderByOpenedAtDesc(Long userId, ShiftStatus status);

    @EntityGraph(attributePaths = {"user", "movements"})
    @Query("SELECT s FROM CashierShift s WHERE s.id = :id")
    Optional<CashierShift> findByIdWithDetails(@Param("id") Long id);

    @EntityGraph(attributePaths = {"user"})
    @Query("""
            SELECT s FROM CashierShift s
            WHERE (:userId IS NULL OR s.user.id = :userId)
              AND (:from IS NULL OR s.openedAt >= :from)
              AND (:to IS NULL OR s.openedAt <= :to)
            ORDER BY s.openedAt DESC
            """)
    List<CashierShift> findShifts(
            @Param("userId") Long userId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
