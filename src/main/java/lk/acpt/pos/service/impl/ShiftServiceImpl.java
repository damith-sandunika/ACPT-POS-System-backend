package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.CashMovementRequest;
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
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.exception.ShiftAlreadyOpenException;
import lk.acpt.pos.repository.CashierShiftRepository;
import lk.acpt.pos.repository.OrderRepository;
import lk.acpt.pos.service.AuthService;
import lk.acpt.pos.service.ShiftService;
import lk.acpt.pos.util.DateRangeUtil;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShiftServiceImpl implements ShiftService {

    private static final List<OrderStatus> PAID_STATUSES = List.of(OrderStatus.COMPLETED, OrderStatus.REFUNDED);

    private final CashierShiftRepository shiftRepository;
    private final OrderRepository orderRepository;
    private final AuthService authService;

    @Override
    @Transactional(readOnly = true)
    public Optional<ShiftResponse> getCurrentShift() {
        User currentUser = authService.getCurrentUser();
        return shiftRepository.findFirstByUserIdAndStatusOrderByOpenedAtDesc(currentUser.getId(), ShiftStatus.OPEN)
                .map(shift -> toResponse(shift, true));
    }

    @Override
    @Transactional
    public ShiftResponse openShift(ShiftOpenRequest request) {
        User currentUser = authService.getCurrentUser();
        if (shiftRepository.existsByUserIdAndStatus(currentUser.getId(), ShiftStatus.OPEN)) {
            throw new ShiftAlreadyOpenException("You already have an open shift. Please close it before opening a new one.");
        }

        BigDecimal openingFloat = MoneyUtil.scale(request.getOpeningFloat());
        CashierShift shift = CashierShift.builder()
                .user(currentUser)
                .status(ShiftStatus.OPEN)
                .openedAt(DateRangeUtil.now())
                .openingFloat(openingFloat)
                .expectedCash(openingFloat)
                .notes(trimOrNull(request.getNotes()))
                .build();

        CashierShift saved = shiftRepository.save(shift);
        log.info("Opened shift #{} for user {} with opening float Rs. {}",
                saved.getId(), currentUser.getUsername(), openingFloat);
        return toResponse(saved, true);
    }

    @Override
    @Transactional
    public ShiftResponse addCashMovement(Long shiftId, CashMovementRequest request) {
        User currentUser = authService.getCurrentUser();
        CashierShift shift = getShiftOrThrow(shiftId);
        verifyAccess(shift, currentUser);

        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new BusinessException("Cannot add cash movement to a closed shift");
        }

        CashDrawerMovement movement = CashDrawerMovement.builder()
                .shift(shift)
                .type(request.getType())
                .amount(MoneyUtil.scale(request.getAmount()))
                .reason(request.getReason().trim())
                .build();
        shift.getMovements().add(movement);

        CashierShift saved = shiftRepository.save(shift);
        log.info("Added {} movement of Rs. {} to shift #{}",
                request.getType(), movement.getAmount(), saved.getId());
        return toResponse(saved, true);
    }

    @Override
    @Transactional
    public ShiftResponse closeShift(Long shiftId, ShiftCloseRequest request) {
        User currentUser = authService.getCurrentUser();
        CashierShift shift = getShiftOrThrow(shiftId);
        verifyAccess(shift, currentUser);

        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new BusinessException("Shift is already closed");
        }

        LocalDateTime closedAt = DateRangeUtil.now();
        ShiftTotals totals = computeTotals(shift, closedAt);

        BigDecimal countedCash = MoneyUtil.scale(request.getCountedCash());
        BigDecimal variance = MoneyUtil.scale(countedCash.subtract(totals.expectedCash));

        shift.setStatus(ShiftStatus.CLOSED);
        shift.setClosedAt(closedAt);
        shift.setCashSalesTotal(totals.cashSalesTotal);
        shift.setCashRefundsTotal(totals.cashRefundsTotal);
        shift.setCashInTotal(totals.cashInTotal);
        shift.setCashOutTotal(totals.cashOutTotal);
        shift.setExpectedCash(totals.expectedCash);
        shift.setCountedCash(countedCash);
        shift.setVariance(variance);
        shift.setCardSalesTotal(totals.cardSalesTotal);
        shift.setLankaQrSalesTotal(totals.lankaQrSalesTotal);
        shift.setBankTransferSalesTotal(totals.bankTransferSalesTotal);
        shift.setTotalOrders(totals.totalOrders);
        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            shift.setNotes(request.getNotes().trim());
        }

        CashierShift saved = shiftRepository.save(shift);
        log.info("Closed shift #{} for user {}: expected Rs. {}, counted Rs. {}, variance Rs. {}",
                saved.getId(), shift.getUser().getUsername(), totals.expectedCash, countedCash, variance);
        return toResponse(saved, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftResponse> findAll(LocalDate from, LocalDate to, Long userId) {
        User currentUser = authService.getCurrentUser();
        Long effectiveUserId = (currentUser.getRole() == Role.CASHIER) ? currentUser.getId() : userId;
        LocalDateTime fromDt = (from != null) ? DateRangeUtil.startOfDay(from) : null;
        LocalDateTime toDt = (to != null) ? DateRangeUtil.endOfDay(to) : null;

        return shiftRepository.findShifts(effectiveUserId, fromDt, toDt).stream()
                .map(s -> toResponse(s, s.getStatus() == ShiftStatus.OPEN))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ShiftResponse findById(Long id) {
        User currentUser = authService.getCurrentUser();
        CashierShift shift = getShiftOrThrow(id);
        verifyAccess(shift, currentUser);
        return toResponse(shift, shift.getStatus() == ShiftStatus.OPEN);
    }

    private CashierShift getShiftOrThrow(Long id) {
        return shiftRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shift not found with id: " + id));
    }

    private void verifyAccess(CashierShift shift, User currentUser) {
        if (currentUser.getRole() != Role.ADMIN && !shift.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to access this shift");
        }
    }

    private ShiftTotals computeTotals(CashierShift shift, LocalDateTime endTime) {
        Long cashierId = shift.getUser().getId();
        LocalDateTime startTime = shift.getOpenedAt();

        List<Order> paidOrders = orderRepository.findPaidOrdersByCashierInRange(
                cashierId, PAID_STATUSES, startTime, endTime
        );
        List<Order> refundedOrders = orderRepository.findRefundedOrdersByCashierInRange(
                cashierId, startTime, endTime
        );

        BigDecimal cashSales = MoneyUtil.ZERO;
        BigDecimal cardSales = MoneyUtil.ZERO;
        BigDecimal lankaQrSales = MoneyUtil.ZERO;
        BigDecimal bankTransferSales = MoneyUtil.ZERO;

        for (Order order : paidOrders) {
            if (order.getPayments() == null) {
                continue;
            }
            for (Payment p : order.getPayments()) {
                if (p.getMethod() == PaymentMethod.CASH) {
                    cashSales = cashSales.add(p.getAmount());
                } else if (p.getMethod() == PaymentMethod.CARD) {
                    cardSales = cardSales.add(p.getAmount());
                } else if (p.getMethod() == PaymentMethod.LANKA_QR) {
                    lankaQrSales = lankaQrSales.add(p.getAmount());
                } else if (p.getMethod() == PaymentMethod.BANK_TRANSFER) {
                    bankTransferSales = bankTransferSales.add(p.getAmount());
                }
            }
        }

        BigDecimal cashRefunds = MoneyUtil.ZERO;
        for (Order refunded : refundedOrders) {
            if (refunded.getPayments() == null) {
                continue;
            }
            for (Payment p : refunded.getPayments()) {
                if (p.getMethod() == PaymentMethod.CASH) {
                    cashRefunds = cashRefunds.add(p.getAmount());
                }
            }
        }

        BigDecimal cashIn = MoneyUtil.ZERO;
        BigDecimal cashOut = MoneyUtil.ZERO;
        if (shift.getMovements() != null) {
            for (CashDrawerMovement m : shift.getMovements()) {
                if (m.getType() == CashMovementType.CASH_IN) {
                    cashIn = cashIn.add(m.getAmount());
                } else if (m.getType() == CashMovementType.CASH_OUT) {
                    cashOut = cashOut.add(m.getAmount());
                }
            }
        }

        cashSales = MoneyUtil.scale(cashSales);
        cashRefunds = MoneyUtil.scale(cashRefunds);
        cashIn = MoneyUtil.scale(cashIn);
        cashOut = MoneyUtil.scale(cashOut);
        cardSales = MoneyUtil.scale(cardSales);
        lankaQrSales = MoneyUtil.scale(lankaQrSales);
        bankTransferSales = MoneyUtil.scale(bankTransferSales);

        BigDecimal expectedCash = MoneyUtil.scale(
                shift.getOpeningFloat()
                        .add(cashSales)
                        .subtract(cashRefunds)
                        .add(cashIn)
                        .subtract(cashOut)
        );

        return new ShiftTotals(
                cashSales,
                cashRefunds,
                cashIn,
                cashOut,
                expectedCash,
                cardSales,
                lankaQrSales,
                bankTransferSales,
                paidOrders.size()
        );
    }

    private ShiftResponse toResponse(CashierShift shift, boolean computeLive) {
        List<ShiftResponse.MovementItem> movements = shift.getMovements() == null ? List.of() :
                shift.getMovements().stream()
                        .map(m -> ShiftResponse.MovementItem.builder()
                                .id(m.getId())
                                .type(m.getType())
                                .amount(m.getAmount())
                                .reason(m.getReason())
                                .createdAt(m.getCreatedAt())
                                .build())
                        .toList();

        if (computeLive) {
            ShiftTotals live = computeTotals(shift, DateRangeUtil.now());
            return ShiftResponse.builder()
                    .id(shift.getId())
                    .userId(shift.getUser().getId())
                    .userName(shift.getUser().getFullName())
                    .status(shift.getStatus())
                    .openedAt(shift.getOpenedAt())
                    .closedAt(shift.getClosedAt())
                    .openingFloat(shift.getOpeningFloat())
                    .cashSalesTotal(live.cashSalesTotal)
                    .cashRefundsTotal(live.cashRefundsTotal)
                    .cashInTotal(live.cashInTotal)
                    .cashOutTotal(live.cashOutTotal)
                    .expectedCash(live.expectedCash)
                    .countedCash(shift.getCountedCash())
                    .variance(shift.getVariance())
                    .cardSalesTotal(live.cardSalesTotal)
                    .lankaQrSalesTotal(live.lankaQrSalesTotal)
                    .bankTransferSalesTotal(live.bankTransferSalesTotal)
                    .totalOrders(live.totalOrders)
                    .notes(shift.getNotes())
                    .movements(movements)
                    .build();
        }

        return ShiftResponse.builder()
                .id(shift.getId())
                .userId(shift.getUser().getId())
                .userName(shift.getUser().getFullName())
                .status(shift.getStatus())
                .openedAt(shift.getOpenedAt())
                .closedAt(shift.getClosedAt())
                .openingFloat(shift.getOpeningFloat())
                .cashSalesTotal(shift.getCashSalesTotal())
                .cashRefundsTotal(shift.getCashRefundsTotal())
                .cashInTotal(shift.getCashInTotal())
                .cashOutTotal(shift.getCashOutTotal())
                .expectedCash(shift.getExpectedCash())
                .countedCash(shift.getCountedCash())
                .variance(shift.getVariance())
                .cardSalesTotal(shift.getCardSalesTotal())
                .lankaQrSalesTotal(shift.getLankaQrSalesTotal())
                .bankTransferSalesTotal(shift.getBankTransferSalesTotal())
                .totalOrders(shift.getTotalOrders())
                .notes(shift.getNotes())
                .movements(movements)
                .build();
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }

    private record ShiftTotals(
            BigDecimal cashSalesTotal,
            BigDecimal cashRefundsTotal,
            BigDecimal cashInTotal,
            BigDecimal cashOutTotal,
            BigDecimal expectedCash,
            BigDecimal cardSalesTotal,
            BigDecimal lankaQrSalesTotal,
            BigDecimal bankTransferSalesTotal,
            long totalOrders
    ) {
    }
}
