package lk.acpt.pos.repository;

import lk.acpt.pos.entity.Purchase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface PurchaseRepository extends JpaRepository<Purchase, Long>, JpaSpecificationExecutor<Purchase> {

    Optional<Purchase> findTopByPurchaseNoStartingWithOrderByPurchaseNoDesc(String prefix);

    @EntityGraph(attributePaths = {"supplier", "createdBy", "items", "items.ingredient"})
    @Query("SELECT p FROM Purchase p WHERE p.id = :id")
    Optional<Purchase> findByIdWithDetails(@Param("id") Long id);

    long countBySupplierId(Long supplierId);

    @Query("SELECT COALESCE(SUM(p.totalAmount), 0) FROM Purchase p WHERE p.supplier.id = :supplierId")
    BigDecimal sumTotalAmountBySupplierId(@Param("supplierId") Long supplierId);

    @Query("SELECT COALESCE(SUM(p.paidAmount), 0) FROM Purchase p WHERE p.supplier.id = :supplierId")
    BigDecimal sumPaidAmountBySupplierId(@Param("supplierId") Long supplierId);
}
