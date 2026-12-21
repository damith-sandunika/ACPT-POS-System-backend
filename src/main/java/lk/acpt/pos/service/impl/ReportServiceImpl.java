package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.response.report.DashboardResponse;
import lk.acpt.pos.dto.response.report.ItemSalesReportResponse;
import lk.acpt.pos.dto.response.report.LowStockReportResponse;
import lk.acpt.pos.dto.response.report.RevenueReportResponse;
import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.Order;
import lk.acpt.pos.entity.OrderItem;
import lk.acpt.pos.entity.Payment;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.enums.PaymentMethod;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.MenuItemRepository;
import lk.acpt.pos.repository.OrderRepository;
import lk.acpt.pos.service.ReportService;
import lk.acpt.pos.util.DateRangeUtil;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final List<OrderStatus> PAID_STATUSES = List.of(OrderStatus.COMPLETED, OrderStatus.REFUNDED);

    private final IngredientRepository ingredientRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;

    @Override
    public LowStockReportResponse getLowStockReport() {
        List<Ingredient> lowIngredients = ingredientRepository.findLowStockActiveIngredients();

        List<LowStockReportResponse.LowStockIngredient> ingredientRows = lowIngredients.stream()
                .map(i -> {
                    BigDecimal shortage = MoneyUtil.scaleStock(i.getReorderLevel().subtract(i.getCurrentStock()));
                    String status = i.getCurrentStock().compareTo(BigDecimal.ZERO) <= 0 ? "OUT_OF_STOCK" : "LOW";
                    return LowStockReportResponse.LowStockIngredient.builder()
                            .id(i.getId())
                            .name(i.getName())
                            .unit(i.getUnit())
                            .currentStock(i.getCurrentStock())
                            .reorderLevel(i.getReorderLevel())
                            .shortage(shortage)
                            .status(status)
                            .build();
                })
                .toList();

        List<LowStockReportResponse.AffectedMenuItem> affectedItems = List.of();
        if (!lowIngredients.isEmpty()) {
            List<Long> ids = lowIngredients.stream().map(Ingredient::getId).toList();
            List<MenuItem> menuItems = menuItemRepository.findActiveByIngredientIds(ids);
            affectedItems = menuItems.stream()
                    .map(m -> LowStockReportResponse.AffectedMenuItem.builder()
                            .id(m.getId())
                            .code(m.getCode())
                            .name(m.getName())
                            .categoryName(m.getCategory().getName())
                            .build())
                    .toList();
        }

        return LowStockReportResponse.builder()
                .ingredients(ingredientRows)
                .affectedItems(affectedItems)
                .build();
    }

    @Override
    public RevenueReportResponse getDailyRevenue(LocalDate date) {
        LocalDate target = (date != null) ? date : DateRangeUtil.today();
        return buildRevenueReport("DAILY", target, target, true);
    }

    @Override
    public RevenueReportResponse getWeeklyRevenue(LocalDate date) {
        LocalDate target = (date != null) ? date : DateRangeUtil.today();
        LocalDate from = DateRangeUtil.startOfWeek(target);
        LocalDate to = DateRangeUtil.endOfWeek(target);
        return buildRevenueReport("WEEKLY", from, to, false);
    }

    @Override
    public RevenueReportResponse getMonthlyRevenue(int year, int month) {
        LocalDate from = DateRangeUtil.startOfMonth(year, month);
        LocalDate to = DateRangeUtil.endOfMonth(year, month);
        return buildRevenueReport("MONTHLY", from, to, false);
    }

    @Override
    public List<ItemSalesReportResponse> getItemSalesReport(LocalDate from, LocalDate to) {
        LocalDate effectiveFrom = (from != null) ? from : DateRangeUtil.today();
        LocalDate effectiveTo = (to != null) ? to : effectiveFrom;

        List<Order> completedOrders = orderRepository.findPaidOrdersInRange(
                List.of(OrderStatus.COMPLETED),
                DateRangeUtil.startOfDay(effectiveFrom),
                DateRangeUtil.endOfDay(effectiveTo)
        );

        Map<Long, ItemAccumulator> map = new LinkedHashMap<>();
        for (Order order : completedOrders) {
            for (OrderItem oi : order.getItems()) {
                Long itemId = oi.getMenuItem().getId();
                String categoryName = oi.getMenuItem().getCategory() != null
                        ? oi.getMenuItem().getCategory().getName() : "";
                ItemAccumulator acc = map.computeIfAbsent(itemId,
                        id -> new ItemAccumulator(id, oi.getItemName(), categoryName));
                BigDecimal lineNet = oi.getLineTotal().subtract(oi.getAllocatedBillDiscount());
                acc.quantitySold += oi.getQuantity();
                acc.netSales = acc.netSales.add(lineNet);
                acc.cogs = acc.cogs.add(oi.getLineCost());
            }
        }

        return map.values().stream()
                .map(acc -> {
                    BigDecimal netSales = MoneyUtil.scale(acc.netSales);
                    BigDecimal cogs = MoneyUtil.scale(acc.cogs);
                    BigDecimal grossProfit = MoneyUtil.scale(netSales.subtract(cogs));
                    BigDecimal margin = MoneyUtil.safeDividePercent(grossProfit, netSales);
                    return ItemSalesReportResponse.builder()
                            .menuItemId(acc.menuItemId)
                            .itemName(acc.itemName)
                            .categoryName(acc.categoryName)
                            .quantitySold(acc.quantitySold)
                            .netSales(netSales)
                            .cogs(cogs)
                            .grossProfit(grossProfit)
                            .profitMarginPercent(margin)
                            .build();
                })
                .sorted(Comparator.comparing(ItemSalesReportResponse::getNetSales).reversed())
                .toList();
    }

    @Override
    public DashboardResponse getDashboard() {
        LocalDate today = DateRangeUtil.today();
        RevenueReportResponse todayReport = getDailyRevenue(today);
        RevenueReportResponse.Summary s = todayReport.getSummary();

        BigDecimal todayNetSales = MoneyUtil.scale(s.getNetSales().subtract(s.getRefunds()));

        RevenueReportResponse yesterdayReport = getDailyRevenue(today.minusDays(1));
        RevenueReportResponse.Summary ys = yesterdayReport.getSummary();
        BigDecimal yesterdayNetSales = MoneyUtil.scale(ys.getNetSales().subtract(ys.getRefunds()));
        long yesterdayOrders = ys.getOrders();
        BigDecimal yesterdayGrossProfit = ys.getGrossProfit();

        BigDecimal netSalesChangePercent = computeChangePercent(todayNetSales, yesterdayNetSales);
        BigDecimal ordersChangePercent = computeChangePercent(
                BigDecimal.valueOf(s.getOrders()), BigDecimal.valueOf(yesterdayOrders)
        );
        BigDecimal grossProfitChangePercent = computeChangePercent(s.getGrossProfit(), yesterdayGrossProfit);

        long lowStockCount = ingredientRepository.countLowStockActiveIngredients();

        LocalDate sevenDaysAgo = today.minusDays(6);
        RevenueReportResponse last7Report = buildRevenueReport("WEEKLY", sevenDaysAgo, today, false);
        List<DashboardResponse.DailyMetric> last7Days = last7Report.getBreakdown().stream()
                .map(row -> DashboardResponse.DailyMetric.builder()
                        .date(LocalDate.parse(row.getLabel()))
                        .netSales(row.getNetSales())
                        .grossProfit(row.getGrossProfit())
                        .build())
                .toList();

        List<DashboardResponse.TopItem> topItemsToday = getItemSalesReport(today, today).stream()
                .limit(5)
                .map(item -> DashboardResponse.TopItem.builder()
                        .itemName(item.getItemName())
                        .quantitySold(item.getQuantitySold())
                        .netSales(item.getNetSales())
                        .build())
                .toList();

        return DashboardResponse.builder()
                .todayNetSales(todayNetSales)
                .todayOrders(s.getOrders())
                .todayGrossProfit(s.getGrossProfit())
                .todayProfitMarginPercent(s.getProfitMarginPercent())
                .yesterdayNetSales(yesterdayNetSales)
                .yesterdayOrders(yesterdayOrders)
                .yesterdayGrossProfit(yesterdayGrossProfit)
                .netSalesChangePercent(netSalesChangePercent)
                .ordersChangePercent(ordersChangePercent)
                .grossProfitChangePercent(grossProfitChangePercent)
                .lowStockCount(lowStockCount)
                .last7Days(last7Days)
                .topItemsToday(topItemsToday)
                .build();
    }

    private BigDecimal computeChangePercent(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return current.subtract(previous)
                .multiply(MoneyUtil.HUNDRED)
                .divide(previous.abs(), 1, RoundingMode.HALF_UP);
    }

    private RevenueReportResponse buildRevenueReport(String periodType, LocalDate from, LocalDate to, boolean hourly) {
        LocalDateTime fromDt = DateRangeUtil.startOfDay(from);
        LocalDateTime toDt = DateRangeUtil.endOfDay(to);

        List<Order> paidOrders = orderRepository.findPaidOrdersInRange(PAID_STATUSES, fromDt, toDt);
        List<Order> refundedOrders = orderRepository.findRefundedOrdersInRange(fromDt, toDt);

        Map<String, BucketAccumulator> buckets = new LinkedHashMap<>();
        if (hourly) {
            for (int h = 0; h < 24; h++) {
                String label = String.format("%02d:00", h);
                buckets.put(label, new BucketAccumulator(label));
            }
        } else {
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                String label = d.toString();
                buckets.put(label, new BucketAccumulator(label));
            }
        }

        Map<PaymentMethod, BigDecimal> byPaymentMethod = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod pm : PaymentMethod.values()) {
            byPaymentMethod.put(pm, MoneyUtil.ZERO);
        }

        Map<OrderType, BigDecimal> byOrderType = new EnumMap<>(OrderType.class);
        for (OrderType ot : OrderType.values()) {
            byOrderType.put(ot, MoneyUtil.ZERO);
        }

        long orderCount = 0;
        BigDecimal grossSales = MoneyUtil.ZERO;
        BigDecimal discounts = MoneyUtil.ZERO;
        BigDecimal serviceCharge = MoneyUtil.ZERO;
        BigDecimal cogs = MoneyUtil.ZERO;

        for (Order o : paidOrders) {
            orderCount++;
            BigDecimal orderDiscounts = o.getItemDiscountTotal().add(o.getBillDiscountAmount());
            BigDecimal orderNet = o.getSubTotal().subtract(o.getBillDiscountAmount());

            grossSales = grossSales.add(o.getGrossTotal());
            discounts = discounts.add(orderDiscounts);
            serviceCharge = serviceCharge.add(o.getServiceChargeAmount());
            cogs = cogs.add(o.getTotalCost());

            if (o.getPayments() != null) {
                for (Payment p : o.getPayments()) {
                    byPaymentMethod.merge(p.getMethod(), p.getAmount(), BigDecimal::add);
                }
            }
            byOrderType.merge(o.getOrderType(), o.getGrandTotal(), BigDecimal::add);

            String key = bucketKey(o.getPaidAt(), hourly);
            BucketAccumulator bucket = buckets.get(key);
            if (bucket != null) {
                bucket.orders++;
                bucket.netSales = bucket.netSales.add(orderNet);
                bucket.cogs = bucket.cogs.add(o.getTotalCost());
            }
        }

        BigDecimal refunds = MoneyUtil.ZERO;
        BigDecimal refundedTotals = MoneyUtil.ZERO;
        for (Order r : refundedOrders) {
            BigDecimal refundNet = r.getSubTotal().subtract(r.getBillDiscountAmount());
            refunds = refunds.add(refundNet);
            refundedTotals = refundedTotals.add(r.getGrandTotal());
            cogs = cogs.subtract(r.getTotalCost());

            if (r.getPayments() != null) {
                for (Payment p : r.getPayments()) {
                    byPaymentMethod.merge(p.getMethod(), p.getAmount().negate(), BigDecimal::add);
                }
            }
            byOrderType.merge(r.getOrderType(), r.getGrandTotal().negate(), BigDecimal::add);

            String key = bucketKey(r.getRefundedAt(), hourly);
            BucketAccumulator bucket = buckets.get(key);
            if (bucket != null) {
                bucket.netSales = bucket.netSales.subtract(refundNet);
                bucket.cogs = bucket.cogs.subtract(r.getTotalCost());
            }
        }

        grossSales = MoneyUtil.scale(grossSales);
        discounts = MoneyUtil.scale(discounts);
        BigDecimal netSales = MoneyUtil.scale(grossSales.subtract(discounts));
        serviceCharge = MoneyUtil.scale(serviceCharge);
        refunds = MoneyUtil.scale(refunds);
        BigDecimal totalCollected = MoneyUtil.scale(netSales.add(serviceCharge).subtract(refundedTotals));
        cogs = MoneyUtil.scale(cogs);
        BigDecimal netAfterRefunds = MoneyUtil.scale(netSales.subtract(refunds));
        BigDecimal grossProfit = MoneyUtil.scale(netAfterRefunds.subtract(cogs));
        BigDecimal profitMarginPercent = MoneyUtil.safeDividePercent(grossProfit, netAfterRefunds);
        BigDecimal averageOrderValue = MoneyUtil.safeDivide(totalCollected, orderCount);

        byPaymentMethod.replaceAll((k, v) -> MoneyUtil.scale(v));
        byOrderType.replaceAll((k, v) -> MoneyUtil.scale(v));

        List<RevenueReportResponse.BreakdownRow> breakdown = new ArrayList<>(buckets.size());
        for (BucketAccumulator b : buckets.values()) {
            BigDecimal bNet = MoneyUtil.scale(b.netSales);
            BigDecimal bCogs = MoneyUtil.scale(b.cogs);
            BigDecimal bProfit = MoneyUtil.scale(bNet.subtract(bCogs));
            BigDecimal bMargin = MoneyUtil.safeDividePercent(bProfit, bNet);
            breakdown.add(RevenueReportResponse.BreakdownRow.builder()
                    .label(b.label)
                    .orders(b.orders)
                    .netSales(bNet)
                    .cogs(bCogs)
                    .grossProfit(bProfit)
                    .profitMarginPercent(bMargin)
                    .build());
        }

        return RevenueReportResponse.builder()
                .period(RevenueReportResponse.PeriodInfo.builder()
                        .type(periodType)
                        .from(from)
                        .to(to)
                        .build())
                .summary(RevenueReportResponse.Summary.builder()
                        .orders(orderCount)
                        .grossSales(grossSales)
                        .discounts(discounts)
                        .netSales(netSales)
                        .serviceCharge(serviceCharge)
                        .refunds(refunds)
                        .totalCollected(totalCollected)
                        .cogs(cogs)
                        .grossProfit(grossProfit)
                        .profitMarginPercent(profitMarginPercent)
                        .averageOrderValue(averageOrderValue)
                        .build())
                .breakdown(breakdown)
                .byPaymentMethod(byPaymentMethod)
                .byOrderType(byOrderType)
                .build();
    }

    private String bucketKey(LocalDateTime dateTime, boolean hourly) {
        if (hourly) {
            return String.format("%02d:00", dateTime.getHour());
        }
        return dateTime.toLocalDate().toString();
    }

    private static final class BucketAccumulator {
        final String label;
        long orders = 0;
        BigDecimal netSales = MoneyUtil.ZERO;
        BigDecimal cogs = MoneyUtil.ZERO;

        BucketAccumulator(String label) {
            this.label = label;
        }
    }

    private static final class ItemAccumulator {
        final Long menuItemId;
        final String itemName;
        final String categoryName;
        long quantitySold = 0;
        BigDecimal netSales = MoneyUtil.ZERO;
        BigDecimal cogs = MoneyUtil.ZERO;

        ItemAccumulator(Long menuItemId, String itemName, String categoryName) {
            this.menuItemId = menuItemId;
            this.itemName = itemName;
            this.categoryName = categoryName;
        }
    }
}
