package lk.acpt.pos.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lk.acpt.pos.enums.ShiftStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "cashier_shifts",
        indexes = {
                @Index(name = "idx_shifts_user_status", columnList = "user_id, status"),
                @Index(name = "idx_shifts_opened_at", columnList = "opened_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CashierShift extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private ShiftStatus status;

    @Column(name = "opened_at", nullable = false)
    private LocalDateTime openedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "opening_float", nullable = false, precision = 12, scale = 2)
    private BigDecimal openingFloat;

    @Builder.Default
    @Column(name = "cash_sales_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashSalesTotal = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "cash_refunds_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashRefundsTotal = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "cash_in_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashInTotal = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "cash_out_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashOutTotal = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "expected_cash", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedCash = BigDecimal.ZERO;

    @Column(name = "counted_cash", precision = 12, scale = 2)
    private BigDecimal countedCash;

    @Column(name = "variance", precision = 12, scale = 2)
    private BigDecimal variance;

    @Builder.Default
    @Column(name = "card_sales_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal cardSalesTotal = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "lanka_qr_sales_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lankaQrSalesTotal = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "bank_transfer_sales_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal bankTransferSalesTotal = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "total_orders", nullable = false)
    private long totalOrders = 0;

    @Column(name = "notes", length = 255)
    private String notes;

    @Builder.Default
    @BatchSize(size = 50)
    @OrderBy("createdAt ASC")
    @OneToMany(mappedBy = "shift", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CashDrawerMovement> movements = new ArrayList<>();
}
