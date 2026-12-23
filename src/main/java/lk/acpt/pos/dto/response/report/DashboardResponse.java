package lk.acpt.pos.dto.response.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {

    private BigDecimal todayNetSales;
    private long todayOrders;
    private BigDecimal todayGrossProfit;
    private BigDecimal todayProfitMarginPercent;
    private BigDecimal yesterdayNetSales;
    private long yesterdayOrders;
    private BigDecimal yesterdayGrossProfit;
    private BigDecimal netSalesChangePercent;
    private BigDecimal ordersChangePercent;
    private BigDecimal grossProfitChangePercent;
    private long lowStockCount;
    private List<DailyMetric> last7Days;
    private List<TopItem> topItemsToday;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyMetric {
        private LocalDate date;
        private BigDecimal netSales;
        private BigDecimal grossProfit;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopItem {
        private String itemName;
        private long quantitySold;
        private BigDecimal netSales;
    }
}
