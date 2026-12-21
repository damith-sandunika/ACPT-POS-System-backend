package lk.acpt.pos.repository;

import lk.acpt.pos.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    @Query("""
            SELECT s FROM Supplier s
            WHERE (:active IS NULL OR s.active = :active)
              AND (:search IS NULL
                   OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR s.phone LIKE CONCAT('%', :search, '%'))
            ORDER BY s.name ASC
            """)
    List<Supplier> search(
            @Param("search") String search,
            @Param("active") Boolean active
    );
}
