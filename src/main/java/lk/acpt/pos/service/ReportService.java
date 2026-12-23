package lk.acpt.pos.service;

import lk.acpt.pos.dto.response.report.DashboardResponse;
import lk.acpt.pos.dto.response.report.ItemSalesReportResponse;
import lk.acpt.pos.dto.response.report.LowStockReportResponse;
import lk.acpt.pos.dto.response.report.RevenueReportResponse;

import java.time.LocalDate;
import java.util.List;

public interface ReportService {

    LowStockReportResponse getLowStockReport();

    RevenueReportResponse getDailyRevenue(LocalDate date);

    RevenueReportResponse getWeeklyRevenue(LocalDate date);

    RevenueReportResponse getMonthlyRevenue(int year, int month);

    List<ItemSalesReportResponse> getItemSalesReport(LocalDate from, LocalDate to);

    DashboardResponse getDashboard();
}
