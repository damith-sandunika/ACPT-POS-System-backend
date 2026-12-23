package lk.acpt.pos.controller;

import lk.acpt.pos.dto.response.report.DashboardResponse;
import lk.acpt.pos.dto.response.report.ItemSalesReportResponse;
import lk.acpt.pos.dto.response.report.LowStockReportResponse;
import lk.acpt.pos.dto.response.report.RevenueReportResponse;
import lk.acpt.pos.service.ReportService;
import lk.acpt.pos.util.DateRangeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/low-stock")
    public ResponseEntity<LowStockReportResponse> getLowStockReport() {
        return ResponseEntity.ok(reportService.getLowStockReport());
    }

    @GetMapping("/revenue/daily")
    public ResponseEntity<RevenueReportResponse> getDailyRevenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(reportService.getDailyRevenue(date));
    }

    @GetMapping("/revenue/weekly")
    public ResponseEntity<RevenueReportResponse> getWeeklyRevenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(reportService.getWeeklyRevenue(date));
    }

    @GetMapping("/revenue/monthly")
    public ResponseEntity<RevenueReportResponse> getMonthlyRevenue(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month
    ) {
        LocalDate today = DateRangeUtil.today();
        int targetYear = (year != null) ? year : today.getYear();
        int targetMonth = (month != null) ? month : today.getMonthValue();
        return ResponseEntity.ok(reportService.getMonthlyRevenue(targetYear, targetMonth));
    }

    @GetMapping("/items")
    public ResponseEntity<List<ItemSalesReportResponse>> getItemSalesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(reportService.getItemSalesReport(from, to));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard() {
        return ResponseEntity.ok(reportService.getDashboard());
    }
}
