package lk.acpt.pos.repository;

import lk.acpt.pos.entity.Order;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.OrderType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findTopByOrderNoStartingWithOrderByOrderNoDesc(String prefix);

    @Query("""
            SELECT o.kotNumber FROM Order o
            WHERE o.kotNumber IS NOT NULL
              AND o.createdAt >= :from AND o.createdAt <= :to
            """)
    List<String> findKotNumbersInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @EntityGraph(attributePaths = {"customer", "cashier", "restaurantTable", "items", "items.menuItem"})
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdWithDetails(@Param("id") Long id);

    List<Order> findByStatusAndOrderTypeAndRestaurantTableIsNotNullOrderByCreatedAtAsc(OrderStatus status, OrderType orderType);

    boolean existsByRestaurantTableId(Long tableId);

    Page<Order> findByCustomerId(Long customerId, Pageable pageable);

    long countByCustomerIdAndStatus(Long customerId, OrderStatus status);

    @Query("""
            SELECT COALESCE(SUM(o.grandTotal), 0)
            FROM Order o
            WHERE o.customer.id = :customerId AND o.status = :status
            """)
    BigDecimal sumGrandTotalByCustomerIdAndStatus(
            @Param("customerId") Long customerId,
            @Param("status") OrderStatus status
    );

    @EntityGraph(attributePaths = {"items", "items.menuItem", "items.menuItem.category"})
    @Query("""
            SELECT DISTINCT o FROM Order o
            WHERE o.status IN :statuses
              AND o.paidAt >= :from AND o.paidAt <= :to
            """)
    List<Order> findPaidOrdersInRange(
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
            SELECT o FROM Order o
            WHERE o.status = lk.acpt.pos.enums.OrderStatus.REFUNDED
              AND o.refundedAt >= :from AND o.refundedAt <= :to
            """)
    List<Order> findRefundedOrdersInRange(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
            SELECT DISTINCT o FROM Order o
            WHERE o.cashier.id = :cashierId
              AND o.status IN :statuses
              AND o.paidAt >= :from AND o.paidAt <= :to
            """)
    List<Order> findPaidOrdersByCashierInRange(
            @Param("cashierId") Long cashierId,
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query("""
            SELECT DISTINCT o FROM Order o
            WHERE o.cashier.id = :cashierId
              AND o.status = lk.acpt.pos.enums.OrderStatus.REFUNDED
              AND o.refundedAt >= :from AND o.refundedAt <= :to
            """)
    List<Order> findRefundedOrdersByCashierInRange(
            @Param("cashierId") Long cashierId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
