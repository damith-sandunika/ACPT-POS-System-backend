package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.DiscountType;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.OrderType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {

    private Long id;
    private String orderNo;
    private String kotNumber;
    private OrderType orderType;
    private Long tableId;
    private String tableNo;
    private OrderStatus status;
    private CustomerSnippet customer;
    private CashierSnippet cashier;
    private List<OrderItemResponse> items;
    private BigDecimal grossTotal;
    private BigDecimal itemDiscountTotal;
    private BigDecimal subTotal;
    private DiscountType billDiscountType;
    private BigDecimal billDiscountValue;
    private BigDecimal billDiscountAmount;
    private String discountNote;
    private BigDecimal serviceChargePercent;
    private BigDecimal serviceChargeAmount;
    private BigDecimal grandTotal;
    private PaymentResponse payment;
    private List<PaymentResponse> payments;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime refundedAt;
    private String cancelRefundReason;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerSnippet {
        private Long id;
        private String name;
        private String phone;
        private String address;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CashierSnippet {
        private Long id;
        private String fullName;
    }
}
