package lk.acpt.pos.controller;

import jakarta.validation.Valid;
import lk.acpt.pos.dto.request.CancelRefundRequest;
import lk.acpt.pos.dto.request.OrderCreateRequest;
import lk.acpt.pos.dto.request.PayOrderRequest;
import lk.acpt.pos.dto.response.KotResponse;
import lk.acpt.pos.dto.response.OrderCalculationResponse;
import lk.acpt.pos.dto.response.OrderResponse;
import lk.acpt.pos.dto.response.OrderSummaryResponse;
import lk.acpt.pos.dto.response.PageResponse;
import lk.acpt.pos.dto.response.ReceiptResponse;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.enums.PaymentMethod;
import lk.acpt.pos.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/calculate")
    public ResponseEntity<OrderCalculationResponse> calculate(@Valid @RequestBody OrderCreateRequest request) {
        return ResponseEntity.ok(orderService.calculate(request));
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrderResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody OrderCreateRequest request
    ) {
        return ResponseEntity.ok(orderService.update(id, request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderSummaryResponse>> findAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) OrderType type,
            @RequestParam(required = false) Long cashierId,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(orderService.findAll(from, to, status, type, cashierId, paymentMethod, search, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.findById(id));
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<OrderResponse> pay(
            @PathVariable Long id,
            @Valid @RequestBody PayOrderRequest request
    ) {
        return ResponseEntity.ok(orderService.pay(id, request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancel(
            @PathVariable Long id,
            @Valid @RequestBody CancelRefundRequest request
    ) {
        return ResponseEntity.ok(orderService.cancel(id, request));
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderResponse> refund(
            @PathVariable Long id,
            @Valid @RequestBody CancelRefundRequest request
    ) {
        return ResponseEntity.ok(orderService.refund(id, request));
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<ReceiptResponse> getReceipt(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getReceipt(id));
    }

    @GetMapping("/{id}/kot")
    public ResponseEntity<KotResponse> getKot(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getKot(id));
    }
}
