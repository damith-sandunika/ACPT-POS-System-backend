package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.ShiftCloseRequest;
import lk.acpt.pos.dto.request.ShiftOpenRequest;
import lk.acpt.pos.dto.response.ShiftResponse;
import lk.acpt.pos.entity.CashDrawerMovement;
import lk.acpt.pos.entity.CashierShift;
import lk.acpt.pos.entity.Order;
import lk.acpt.pos.entity.Payment;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.CashMovementType;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.PaymentMethod;
import lk.acpt.pos.enums.Role;
import lk.acpt.pos.enums.ShiftStatus;
import lk.acpt.pos.exception.ShiftAlreadyOpenException;
import lk.acpt.pos.repository.CashierShiftRepository;
import lk.acpt.pos.repository.OrderRepository;
import lk.acpt.pos.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShiftServiceImplTest {

    @Mock
    private CashierShiftRepository shiftRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AuthService authService;

    @InjectMocks
    private ShiftServiceImpl shiftService;

    private User cashier;

    @BeforeEach
    void setUp() {
        cashier = User.builder()
                .fullName("Nimal Perera")
                .username("cashier")
                .role(Role.CASHIER)
                .active(true)
                .build();
        cashier.setId(2L);
    }

    @Test
    void openShift_whenAlreadyOpen_throwsShiftAlreadyOpenException() {
        when(authService.getCurrentUser()).thenReturn(cashier);
        when(shiftRepository.existsByUserIdAndStatus(2L, ShiftStatus.OPEN)).thenReturn(true);

        ShiftOpenRequest req = ShiftOpenRequest.builder()
                .openingFloat(new BigDecimal("5000.00"))
                .build();

        assertThatThrownBy(() -> shiftService.openShift(req))
                .isInstanceOf(ShiftAlreadyOpenException.class);
    }

    @Test
    void closeShift_computesExpectedCashVarianceAndPaymentMethodTotals() {
        CashierShift shift = CashierShift.builder()
                .user(cashier)
                .status(ShiftStatus.OPEN)
                .openedAt(LocalDateTime.of(2026, 12, 21, 9, 0))
                .openingFloat(new BigDecimal("5000.00"))
                .movements(new ArrayList<>(List.of(
                        CashDrawerMovement.builder()
                                .type(CashMovementType.CASH_IN)
                                .amount(new BigDecimal("1000.00"))
                                .reason("Extra change float")
                                .build(),
                        CashDrawerMovement.builder()
                                .type(CashMovementType.CASH_OUT)
                                .amount(new BigDecimal("750.00"))
                                .reason("Bought ice")
                                .build()
                )))
                .build();
        shift.setId(10L);

        Order order1 = Order.builder()
                .status(OrderStatus.COMPLETED)
                .payments(List.of(
                        Payment.builder().method(PaymentMethod.CASH).amount(new BigDecimal("3500.00")).build(),
                        Payment.builder().method(PaymentMethod.LANKA_QR).amount(new BigDecimal("1500.00")).build()
                ))
                .build();
        Order order2 = Order.builder()
                .status(OrderStatus.COMPLETED)
                .payments(List.of(
                        Payment.builder().method(PaymentMethod.CARD).amount(new BigDecimal("2200.00")).build(),
                        Payment.builder().method(PaymentMethod.BANK_TRANSFER).amount(new BigDecimal("800.00")).build()
                ))
                .build();
        Order refundedOrder = Order.builder()
                .status(OrderStatus.REFUNDED)
                .payments(List.of(
                        Payment.builder().method(PaymentMethod.CASH).amount(new BigDecimal("500.00")).build()
                ))
                .build();

        when(authService.getCurrentUser()).thenReturn(cashier);
        when(shiftRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(shift));
        when(orderRepository.findPaidOrdersByCashierInRange(eq(2L), any(), any(), any()))
                .thenReturn(List.of(order1, order2, refundedOrder));
        when(orderRepository.findRefundedOrdersByCashierInRange(eq(2L), any(), any()))
                .thenReturn(List.of(refundedOrder));
        when(shiftRepository.save(any(CashierShift.class))).thenAnswer(inv -> inv.getArgument(0));

        // cashSales = 3500 + 500 = 4000
        // cashRefunds = 500
        // cashIn = 1000, cashOut = 750
        // expectedCash = 5000 + 4000 - 500 + 1000 - 750 = 8750.00
        // countedCash = 8600.00 => variance = -150.00 (shortage)
        ShiftResponse closed = shiftService.closeShift(10L, ShiftCloseRequest.builder()
                .countedCash(new BigDecimal("8600.00"))
                .notes("End of shift")
                .build());

        assertThat(closed.getStatus()).isEqualTo(ShiftStatus.CLOSED);
        assertThat(closed.getTotalOrders()).isEqualTo(3);
        assertThat(closed.getCashSalesTotal()).isEqualByComparingTo("4000.00");
        assertThat(closed.getCashRefundsTotal()).isEqualByComparingTo("500.00");
        assertThat(closed.getCashInTotal()).isEqualByComparingTo("1000.00");
        assertThat(closed.getCashOutTotal()).isEqualByComparingTo("750.00");
        assertThat(closed.getExpectedCash()).isEqualByComparingTo("8750.00");
        assertThat(closed.getCountedCash()).isEqualByComparingTo("8600.00");
        assertThat(closed.getVariance()).isEqualByComparingTo("-150.00");
        assertThat(closed.getCardSalesTotal()).isEqualByComparingTo("2200.00");
        assertThat(closed.getLankaQrSalesTotal()).isEqualByComparingTo("1500.00");
        assertThat(closed.getBankTransferSalesTotal()).isEqualByComparingTo("800.00");
    }
}
