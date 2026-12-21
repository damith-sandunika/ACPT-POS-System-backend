package lk.acpt.pos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Settings {

    public static final Long DEFAULT_ID = 1L;

    @Id
    private Long id;

    @Column(name = "shop_name", nullable = false, length = 100)
    private String shopName;

    @Column(name = "shop_address", nullable = false, length = 255)
    private String shopAddress;

    @Column(name = "shop_phone", nullable = false, length = 30)
    private String shopPhone;

    @Column(name = "receipt_footer", length = 255)
    private String receiptFooter;

    @Column(name = "service_charge_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal serviceChargePercent;

    @Column(name = "max_cashier_discount_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxCashierDiscountPercent;
}
