package lk.acpt.pos.service;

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
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface OrderService {

    OrderCalculationResponse calculate(OrderCreateRequest request);

    OrderResponse create(OrderCreateRequest request);

    OrderResponse update(Long id, OrderCreateRequest request);

    PageResponse<OrderSummaryResponse> findAll(
            LocalDate from,
            LocalDate to,
            OrderStatus status,
            OrderType type,
            Long cashierId,
            PaymentMethod paymentMethod,
            String search,
            Pageable pageable
    );

    OrderResponse findById(Long id);

    OrderResponse pay(Long id, PayOrderRequest request);

    OrderResponse cancel(Long id, CancelRefundRequest request);

    OrderResponse refund(Long id, CancelRefundRequest request);

    ReceiptResponse getReceipt(Long id);

    KotResponse getKot(Long id);
}
