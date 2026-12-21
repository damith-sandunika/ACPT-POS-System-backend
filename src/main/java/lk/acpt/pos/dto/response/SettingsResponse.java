package lk.acpt.pos.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettingsResponse {
    private String shopName;
    private String shopAddress;
    private String shopPhone;
    private String receiptFooter;
    private BigDecimal serviceChargePercent;
    private BigDecimal maxCashierDiscountPercent;
}
