package lk.acpt.pos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lk.acpt.pos.enums.DiscountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
        name = "order_items",
        indexes = @Index(name = "idx_order_items_order", columnList = "order_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_item_id", nullable = false)
    private MenuItem menuItem;

    @Column(name = "item_name", nullable = false, length = 100)
    private String itemName;

    @Column(name = "portion_name", length = 60)
    private String portionName;

    @Column(name = "modifiers_summary", length = 255)
    private String modifiersSummary;

    @Builder.Default
    @Column(name = "modifiers_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal modifiersPrice = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "modifiers_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal modifiersCost = BigDecimal.ZERO;

    @Column(name = "kitchen_note", length = 255)
    private String kitchenNote;

    @Builder.Default
    @Column(name = "recipe_multiplier", nullable = false, precision = 8, scale = 3)
    private BigDecimal recipeMultiplier = new BigDecimal("1.000");

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "line_subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineSubtotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", length = 10)
    private DiscountType discountType;

    @Column(name = "discount_value", precision = 12, scale = 2)
    private BigDecimal discountValue;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "allocated_bill_discount", nullable = false, precision = 12, scale = 2)
    private BigDecimal allocatedBillDiscount;

    @Column(name = "line_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineCost;
}
