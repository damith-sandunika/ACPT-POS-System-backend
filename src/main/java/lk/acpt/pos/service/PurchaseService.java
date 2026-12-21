package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.PurchaseCreateRequest;
import lk.acpt.pos.dto.request.PurchasePaymentUpdateRequest;
import lk.acpt.pos.dto.response.PageResponse;
import lk.acpt.pos.dto.response.PurchaseResponse;
import lk.acpt.pos.dto.response.PurchaseSummaryResponse;
import lk.acpt.pos.enums.PurchasePaymentStatus;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface PurchaseService {

    PageResponse<PurchaseSummaryResponse> findAll(
            Long supplierId,
            PurchasePaymentStatus paymentStatus,
            LocalDate from,
            LocalDate to,
            Pageable pageable
    );

    PurchaseResponse findById(Long id);

    PurchaseResponse create(PurchaseCreateRequest request);

    PurchaseResponse addPayment(Long id, PurchasePaymentUpdateRequest request);
}
