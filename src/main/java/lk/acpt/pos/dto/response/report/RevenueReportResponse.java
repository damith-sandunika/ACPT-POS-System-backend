package lk.acpt.pos.dto.response.report;

import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevenueReportResponse {

    private PeriodInfo period;
    private Summary summary;
    private List<BreakdownRow> breakdown;
    private Map<PaymentMethod, BigDecimal> byPaymentMethod;
    private Map<OrderType, BigDecimal> byOrderType;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PeriodInfo {
        private String type;
        private LocalDate from;
        private LocalDate to;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Summary {
        private long orders;
        private BigDecimal grossSales;
        private BigDecimal discounts;
        private BigDecimal netSales;
        private BigDecimal serviceCharge;
        private BigDecimal refunds;
        private BigDecimal totalCollected;
        private BigDecimal cogs;
        private BigDecimal grossProfit;
        private BigDecimal profitMarginPercent;
        private BigDecimal averageOrderValue;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BreakdownRow {
        private String label;
        private long orders;
        private BigDecimal netSales;
        private BigDecimal cogs;
        private BigDecimal grossProfit;
        private BigDecimal profitMarginPercent;
    }
}
