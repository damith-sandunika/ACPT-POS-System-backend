package lk.acpt.pos.controller;

import jakarta.validation.Valid;
import lk.acpt.pos.dto.request.PurchaseCreateRequest;
import lk.acpt.pos.dto.request.PurchasePaymentUpdateRequest;
import lk.acpt.pos.dto.response.PageResponse;
import lk.acpt.pos.dto.response.PurchaseResponse;
import lk.acpt.pos.dto.response.PurchaseSummaryResponse;
import lk.acpt.pos.enums.PurchasePaymentStatus;
import lk.acpt.pos.service.PurchaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/purchases")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class PurchaseController {

    private final PurchaseService purchaseService;

    @GetMapping
    public ResponseEntity<PageResponse<PurchaseSummaryResponse>> findAll(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) PurchasePaymentStatus paymentStatus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(purchaseService.findAll(supplierId, paymentStatus, from, to, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseService.findById(id));
    }

    @PostMapping
    public ResponseEntity<PurchaseResponse> create(@Valid @RequestBody PurchaseCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(purchaseService.create(request));
    }

    @PatchMapping("/{id}/payment")
    public ResponseEntity<PurchaseResponse> addPayment(
            @PathVariable Long id,
            @Valid @RequestBody PurchasePaymentUpdateRequest request
    ) {
        return ResponseEntity.ok(purchaseService.addPayment(id, request));
    }
}
