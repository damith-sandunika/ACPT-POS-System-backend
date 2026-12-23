package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.response.report.DashboardResponse;
import lk.acpt.pos.dto.response.report.LowStockReportResponse;
import lk.acpt.pos.dto.response.report.RevenueReportResponse;
import lk.acpt.pos.entity.Category;
import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.Order;
import lk.acpt.pos.entity.Payment;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.enums.PaymentMethod;
import lk.acpt.pos.enums.Unit;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.MenuItemRepository;
import lk.acpt.pos.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private IngredientRepository ingredientRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private ReportServiceImpl reportService;

    @Test
    void lowStockReport_calculatesShortageStatusAndAffectedItems() {
        Ingredient chicken = Ingredient.builder()
                .name("Chicken")
                .unit(Unit.KG)
                .currentStock(new BigDecimal("2.000"))
                .reorderLevel(new BigDecimal("5.000"))
                .unitCost(new BigDecimal("1600.00"))
                .active(true)
                .build();
        chicken.setId(1L);

        Ingredient egg = Ingredient.builder()
                .name("Egg")
                .unit(Unit.PCS)
                .currentStock(new BigDecimal("0.000"))
                .reorderLevel(new BigDecimal("24.000"))
                .unitCost(new BigDecimal("45.00"))
                .active(true)
                .build();
        egg.setId(2L);

        Category kottu = Category.builder().name("Kottu").build();
        MenuItem item = MenuItem.builder().code("KOT-CHK").name("Chicken Kottu").category(kottu).build();
        item.setId(10L);

        when(ingredientRepository.findLowStockActiveIngredients()).thenReturn(List.of(chicken, egg));
        when(menuItemRepository.findActiveByIngredientIds(List.of(1L, 2L))).thenReturn(List.of(item));

        LowStockReportResponse report = reportService.getLowStockReport();

        assertThat(report.getIngredients()).hasSize(2);
        assertThat(report.getIngredients().get(0).getShortage()).isEqualByComparingTo("3.000");
        assertThat(report.getIngredients().get(0).getStatus()).isEqualTo("LOW");
        assertThat(report.getIngredients().get(1).getStatus()).isEqualTo("OUT_OF_STOCK");
        assertThat(report.getAffectedItems()).hasSize(1);
        assertThat(report.getAffectedItems().get(0).getCode()).isEqualTo("KOT-CHK");
    }

    @Test
    void dailyRevenueReport_aggregatesSummaryBreakdownAndProfitMargin() {
        LocalDate date = LocalDate.of(2026, 12, 21);

        Order order = Order.builder()
                .orderNo("ORD-20261221-0001")
                .orderType(OrderType.DINE_IN)
                .status(OrderStatus.COMPLETED)
                .grossTotal(new BigDecimal("3850.00"))
                .itemDiscountTotal(new BigDecimal("240.00"))
                .subTotal(new BigDecimal("3610.00"))
                .billDiscountAmount(new BigDecimal("110.00"))
                .serviceChargePercent(new BigDecimal("10.00"))
                .serviceChargeAmount(new BigDecimal("350.00"))
                .grandTotal(new BigDecimal("3850.00"))
                .totalCost(new BigDecimal("2100.00"))
                .paidAt(LocalDateTime.of(2026, 12, 21, 12, 30))
                .payments(List.of(
                        Payment.builder().method(PaymentMethod.CASH).amount(new BigDecimal("2000.00")).build(),
                        Payment.builder().method(PaymentMethod.LANKA_QR).amount(new BigDecimal("1850.00")).build()
                ))
                .build();

        when(orderRepository.findPaidOrdersInRange(any(), any(), any())).thenReturn(List.of(order));
        when(orderRepository.findRefundedOrdersInRange(any(), any())).thenReturn(List.of());

        RevenueReportResponse report = reportService.getDailyRevenue(date);

        assertThat(report.getPeriod().getType()).isEqualTo("DAILY");
        assertThat(report.getSummary().getOrders()).isEqualTo(1);
        assertThat(report.getSummary().getGrossSales()).isEqualByComparingTo("3850.00");
        assertThat(report.getSummary().getDiscounts()).isEqualByComparingTo("350.00");
        assertThat(report.getSummary().getNetSales()).isEqualByComparingTo("3500.00");
        assertThat(report.getSummary().getServiceCharge()).isEqualByComparingTo("350.00");
        assertThat(report.getSummary().getTotalCollected()).isEqualByComparingTo("3850.00");
        assertThat(report.getSummary().getCogs()).isEqualByComparingTo("2100.00");
        assertThat(report.getSummary().getGrossProfit()).isEqualByComparingTo("1400.00");
        assertThat(report.getSummary().getProfitMarginPercent()).isEqualByComparingTo("40.00");
        assertThat(report.getSummary().getAverageOrderValue()).isEqualByComparingTo("3850.00");

        assertThat(report.getByPaymentMethod().get(PaymentMethod.CASH)).isEqualByComparingTo("2000.00");
        assertThat(report.getByPaymentMethod().get(PaymentMethod.CARD)).isEqualByComparingTo("0.00");
        assertThat(report.getByPaymentMethod().get(PaymentMethod.LANKA_QR)).isEqualByComparingTo("1850.00");
        assertThat(report.getByPaymentMethod().get(PaymentMethod.BANK_TRANSFER)).isEqualByComparingTo("0.00");
        assertThat(report.getByOrderType().get(OrderType.DINE_IN)).isEqualByComparingTo("3850.00");

        BigDecimal breakdownNetSum = report.getBreakdown().stream()
                .map(RevenueReportResponse.BreakdownRow::getNetSales)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(breakdownNetSum).isEqualByComparingTo(report.getSummary().getNetSales());
    }

    @Test
    void dashboard_includesYesterdayComparisonAndChangePercentages() {
        LocalDateTime todayNoon = lk.acpt.pos.util.DateRangeUtil.today().atTime(12, 0);
        LocalDateTime yesterdayNoon = lk.acpt.pos.util.DateRangeUtil.today().minusDays(1).atTime(12, 0);

        Order todayOrder = Order.builder()
                .orderType(OrderType.TAKEAWAY)
                .status(OrderStatus.COMPLETED)
                .grossTotal(new BigDecimal("1500.00"))
                .itemDiscountTotal(BigDecimal.ZERO)
                .subTotal(new BigDecimal("1500.00"))
                .billDiscountAmount(BigDecimal.ZERO)
                .serviceChargePercent(BigDecimal.ZERO)
                .serviceChargeAmount(BigDecimal.ZERO)
                .grandTotal(new BigDecimal("1500.00"))
                .totalCost(new BigDecimal("900.00"))
                .paidAt(todayNoon)
                .payments(List.of(Payment.builder().method(PaymentMethod.CASH).amount(new BigDecimal("1500.00")).build()))
                .items(List.of())
                .build();

        Order yesterdayOrder = Order.builder()
                .orderType(OrderType.TAKEAWAY)
                .status(OrderStatus.COMPLETED)
                .grossTotal(new BigDecimal("1000.00"))
                .itemDiscountTotal(BigDecimal.ZERO)
                .subTotal(new BigDecimal("1000.00"))
                .billDiscountAmount(BigDecimal.ZERO)
                .serviceChargePercent(BigDecimal.ZERO)
                .serviceChargeAmount(BigDecimal.ZERO)
                .grandTotal(new BigDecimal("1000.00"))
                .totalCost(new BigDecimal("600.00"))
                .paidAt(yesterdayNoon)
                .payments(List.of(Payment.builder().method(PaymentMethod.CASH).amount(new BigDecimal("1000.00")).build()))
                .items(List.of())
                .build();

        // Call order in getDashboard(): today, yesterday, last7Days, itemSales(today)
        when(orderRepository.findPaidOrdersInRange(any(), any(), any()))
                .thenReturn(List.of(todayOrder))
                .thenReturn(List.of(yesterdayOrder))
                .thenReturn(List.of(yesterdayOrder, todayOrder))
                .thenReturn(List.of(todayOrder));
        when(orderRepository.findRefundedOrdersInRange(any(), any())).thenReturn(List.of());
        when(ingredientRepository.countLowStockActiveIngredients()).thenReturn(2L);

        DashboardResponse dashboard = reportService.getDashboard();

        assertThat(dashboard.getTodayNetSales()).isEqualByComparingTo("1500.00");
        assertThat(dashboard.getYesterdayNetSales()).isEqualByComparingTo("1000.00");
        assertThat(dashboard.getNetSalesChangePercent()).isEqualByComparingTo("50.0");
        assertThat(dashboard.getTodayOrders()).isEqualTo(1);
        assertThat(dashboard.getYesterdayOrders()).isEqualTo(1);
        assertThat(dashboard.getOrdersChangePercent()).isEqualByComparingTo("0.0");
        assertThat(dashboard.getTodayGrossProfit()).isEqualByComparingTo("600.00");
        assertThat(dashboard.getYesterdayGrossProfit()).isEqualByComparingTo("400.00");
        assertThat(dashboard.getGrossProfitChangePercent()).isEqualByComparingTo("50.0");
        assertThat(dashboard.getLowStockCount()).isEqualTo(2L);
    }
}
