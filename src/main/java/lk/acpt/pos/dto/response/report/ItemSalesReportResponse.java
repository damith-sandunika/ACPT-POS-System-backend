package lk.acpt.pos.dto.response.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItemSalesReportResponse {
    private Long menuItemId;
    private String itemName;
    private String categoryName;
    private long quantitySold;
    private BigDecimal netSales;
    private BigDecimal cogs;
    private BigDecimal grossProfit;
    private BigDecimal profitMarginPercent;
}
