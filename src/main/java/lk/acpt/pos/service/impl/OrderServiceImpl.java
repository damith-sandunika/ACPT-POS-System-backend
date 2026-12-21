package lk.acpt.pos.service.impl;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lk.acpt.pos.dto.request.CancelRefundRequest;
import lk.acpt.pos.dto.request.OrderCreateRequest;
import lk.acpt.pos.dto.request.OrderItemRequest;
import lk.acpt.pos.dto.request.PayOrderRequest;
import lk.acpt.pos.dto.request.PaymentRequest;
import lk.acpt.pos.dto.response.KotResponse;
import lk.acpt.pos.dto.response.OrderCalculationResponse;
import lk.acpt.pos.dto.response.OrderResponse;
import lk.acpt.pos.dto.response.OrderSummaryResponse;
import lk.acpt.pos.dto.response.PageResponse;
import lk.acpt.pos.dto.response.ReceiptResponse;
import lk.acpt.pos.entity.Customer;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.Order;
import lk.acpt.pos.entity.OrderItem;
import lk.acpt.pos.entity.Payment;
import lk.acpt.pos.entity.RestaurantTable;
import lk.acpt.pos.entity.Settings;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.enums.PaymentMethod;
import lk.acpt.pos.enums.Role;
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.InvalidOrderStateException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.mapper.OrderMapper;
import lk.acpt.pos.repository.CustomerRepository;
import lk.acpt.pos.repository.MenuItemRepository;
import lk.acpt.pos.repository.OrderRepository;
import lk.acpt.pos.repository.RestaurantTableRepository;
import lk.acpt.pos.service.AuthService;
import lk.acpt.pos.service.OrderService;
import lk.acpt.pos.service.PricingService;
import lk.acpt.pos.service.SettingsService;
import lk.acpt.pos.service.StockService;
import lk.acpt.pos.util.DateRangeUtil;
import lk.acpt.pos.util.MoneyUtil;
import lk.acpt.pos.util.OrderNumberGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final MenuItemRepository menuItemRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final PricingService pricingService;
    private final StockService stockService;
    private final SettingsService settingsService;
    private final AuthService authService;
    private final OrderNumberGenerator orderNumberGenerator;
    private final OrderMapper orderMapper;

    @Override
    @Transactional(readOnly = true)
    public OrderCalculationResponse calculate(OrderCreateRequest request) {
        User currentUser = authService.getCurrentUser();
        Settings settings = settingsService.getSettingsEntity();
        Map<Long, MenuItem> menuItems = loadMenuItems(request.getItems(), false);

        PricingService.PricingResult pricing = pricingService.calculate(
                request, menuItems, settings, currentUser.getRole()
        );

        List<OrderCalculationResponse.CalculatedItem> calcItems = pricing.getLines().stream()
                .map(line -> OrderCalculationResponse.CalculatedItem.builder()
                        .menuItemId(line.getMenuItem().getId())
                        .itemName(line.getItemName())
                        .portionName(line.getPortionName())
                        .modifiersSummary(line.getModifiersSummary())
                        .unitPrice(line.getUnitPrice())
                        .quantity(line.getQuantity())
                        .lineSubtotal(line.getLineSubtotal())
                        .discountAmount(line.getDiscountAmount())
                        .lineTotal(line.getLineTotal())
                        .build())
                .toList();

        return OrderCalculationResponse.builder()
                .items(calcItems)
                .grossTotal(pricing.getGrossTotal())
                .itemDiscountTotal(pricing.getItemDiscountTotal())
                .subTotal(pricing.getSubTotal())
                .billDiscountAmount(pricing.getBillDiscountAmount())
                .netAmount(pricing.getNetAmount())
                .serviceChargePercent(pricing.getServiceChargePercent())
                .serviceChargeAmount(pricing.getServiceChargeAmount())
                .grandTotal(pricing.getGrandTotal())
                .build();
    }

    @Override
    @Transactional
    public OrderResponse create(OrderCreateRequest request) {
        User currentUser = authService.getCurrentUser();
        Settings settings = settingsService.getSettingsEntity();
        Customer customer = resolveAndValidateCustomer(request.getOrderType(), request.getCustomerId());
        Map<Long, MenuItem> menuItems = loadMenuItems(request.getItems(), true);

        PricingService.PricingResult pricing = pricingService.calculate(
                request, menuItems, settings, currentUser.getRole()
        );

        RestaurantTable table = resolveTable(request.getOrderType(), request.getTableId());
        String tableNo = resolveTableNo(request.getOrderType(), table, request.getTableNo());

        String orderNo = orderNumberGenerator.nextOrderNumber();
        String kotNumber = orderNumberGenerator.nextKotNumber();
        Order order = Order.builder()
                .orderNo(orderNo)
                .kotNumber(kotNumber)
                .orderType(request.getOrderType())
                .restaurantTable(table)
                .tableNo(tableNo)
                .status(OrderStatus.PENDING)
                .customer(customer)
                .cashier(currentUser)
                .discountNote(trimOrNull(request.getDiscountNote()))
                .build();

        applyPricingToOrder(order, pricing);

        stockService.deductForOrder(orderNo, order.getItems(), currentUser);

        if (request.getPayments() != null && !request.getPayments().isEmpty()) {
            applyPayments(order, request.getPayments());
        } else if (request.getPayment() != null) {
            applyPayments(order, List.of(request.getPayment()));
        }

        Order saved = orderRepository.save(order);
        log.info("Created order {} ({}, total Rs. {})", saved.getOrderNo(), saved.getStatus(), saved.getGrandTotal());
        return orderMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse update(Long id, OrderCreateRequest request) {
        Order order = getOrderOrThrow(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException("Only PENDING orders can be edited");
        }

        User currentUser = authService.getCurrentUser();
        Settings settings = settingsService.getSettingsEntity();
        Customer customer = resolveAndValidateCustomer(request.getOrderType(), request.getCustomerId());
        Map<Long, MenuItem> menuItems = loadMenuItems(request.getItems(), true);

        PricingService.PricingResult pricing = pricingService.calculate(
                request, menuItems, settings, currentUser.getRole()
        );

        List<OrderItem> oldItems = new ArrayList<>(order.getItems());

        RestaurantTable table = resolveTable(request.getOrderType(), request.getTableId());
        String tableNo = resolveTableNo(request.getOrderType(), table, request.getTableNo());

        order.setOrderType(request.getOrderType());
        order.setRestaurantTable(table);
        order.setTableNo(tableNo);
        order.setCustomer(customer);
        order.setDiscountNote(trimOrNull(request.getDiscountNote()));

        order.getItems().clear();
        applyPricingToOrder(order, pricing);

        stockService.adjustForOrderUpdate(order.getOrderNo(), oldItems, order.getItems(), currentUser);

        Order saved = orderRepository.save(order);
        log.info("Updated pending order {} (total Rs. {})", saved.getOrderNo(), saved.getGrandTotal());
        return orderMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> findAll(
            LocalDate from,
            LocalDate to,
            OrderStatus status,
            OrderType type,
            Long cashierId,
            PaymentMethod paymentMethod,
            String search,
            Pageable pageable
    ) {
        User currentUser = authService.getCurrentUser();
        Long effectiveCashierId = (currentUser.getRole() == Role.CASHIER) ? currentUser.getId() : cashierId;
        String normalizedSearch = trimOrNull(search);

        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), DateRangeUtil.startOfDay(from)));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), DateRangeUtil.endOfDay(to)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("orderType"), type));
            }
            if (effectiveCashierId != null) {
                predicates.add(cb.equal(root.get("cashier").get("id"), effectiveCashierId));
            }
            if (paymentMethod != null) {
                query.distinct(true);
                Join<Order, Payment> paymentJoin = root.join("payments", JoinType.INNER);
                predicates.add(cb.equal(paymentJoin.get("method"), paymentMethod));
            }
            if (normalizedSearch != null) {
                String pattern = "%" + normalizedSearch.toLowerCase() + "%";
                Join<Order, Customer> customerJoin = root.join("customer", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("orderNo")), pattern),
                        cb.like(cb.lower(customerJoin.get("name")), pattern),
                        cb.like(customerJoin.get("phone"), "%" + normalizedSearch + "%")
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<OrderSummaryResponse> page = orderRepository.findAll(spec, pageable)
                .map(orderMapper::toSummaryResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        return orderMapper.toResponse(getOrderOrThrow(id));
    }

    @Override
    @Transactional
    public OrderResponse pay(Long id, PayOrderRequest request) {
        Order order = getOrderOrThrow(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException("Only PENDING orders can be paid");
        }

        List<PaymentRequest> paymentRequests;
        if (request.getPayments() != null && !request.getPayments().isEmpty()) {
            paymentRequests = request.getPayments();
        } else if (request.getMethod() != null) {
            paymentRequests = List.of(PaymentRequest.builder()
                    .method(request.getMethod())
                    .amount(request.getAmount())
                    .amountTendered(request.getAmountTendered())
                    .cardReference(request.getCardReference())
                    .reference(request.getReference())
                    .build());
        } else {
            throw new BusinessException("Payment method or split payments are required");
        }

        applyPayments(order, paymentRequests);
        Order saved = orderRepository.save(order);
        log.info("Paid order {} with {} payment leg(s) (Rs. {})",
                saved.getOrderNo(), saved.getPayments().size(), saved.getGrandTotal());
        return orderMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse cancel(Long id, CancelRefundRequest request) {
        Order order = getOrderOrThrow(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException("Only PENDING orders can be cancelled");
        }

        User currentUser = authService.getCurrentUser();
        String reason = request.getReason().trim();
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(DateRangeUtil.now());
        order.setCancelRefundReason(reason);
        order.setCancelledRefundedBy(currentUser);

        stockService.restoreForOrder(order.getOrderNo(), order.getItems(), "Cancelled: " + reason, currentUser);

        Order saved = orderRepository.save(order);
        log.info("Cancelled order {} by {}: {}", saved.getOrderNo(), currentUser.getUsername(), reason);
        return orderMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OrderResponse refund(Long id, CancelRefundRequest request) {
        Order order = getOrderOrThrow(id);
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new InvalidOrderStateException("Only COMPLETED orders can be refunded");
        }

        User currentUser = authService.getCurrentUser();
        String reason = request.getReason().trim();
        order.setStatus(OrderStatus.REFUNDED);
        order.setRefundedAt(DateRangeUtil.now());
        order.setCancelRefundReason(reason);
        order.setCancelledRefundedBy(currentUser);

        stockService.restoreForOrder(order.getOrderNo(), order.getItems(), "Refunded: " + reason, currentUser);

        Order saved = orderRepository.save(order);
        log.info("Refunded order {} by {}: {}", saved.getOrderNo(), currentUser.getUsername(), reason);
        return orderMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReceiptResponse getReceipt(Long id) {
        Order order = getOrderOrThrow(id);
        return ReceiptResponse.builder()
                .order(orderMapper.toResponse(order))
                .settings(settingsService.getSettings())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public KotResponse getKot(Long id) {
        Order order = getOrderOrThrow(id);
        return KotResponse.builder()
                .order(orderMapper.toResponse(order))
                .settings(settingsService.getSettings())
                .kotNumber(order.getKotNumber())
                .build();
    }

    private Order getOrderOrThrow(Long id) {
        return orderRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
    }

    private Customer resolveAndValidateCustomer(OrderType orderType, Long customerId) {
        Customer customer = null;
        if (customerId != null) {
            customer = customerRepository.findById(customerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + customerId));
        }

        if (orderType == OrderType.DELIVERY) {
            if (customer == null) {
                throw new BusinessException("A customer is required for delivery orders");
            }
            if (customer.getPhone() == null || customer.getPhone().isBlank()
                    || customer.getAddress() == null || customer.getAddress().isBlank()) {
                throw new BusinessException("Delivery orders require a customer with both phone number and address");
            }
        }
        return customer;
    }

    private Map<Long, MenuItem> loadMenuItems(List<OrderItemRequest> items, boolean requireActive) {
        Map<Long, MenuItem> map = new LinkedHashMap<>();
        for (OrderItemRequest req : items) {
            if (map.containsKey(req.getMenuItemId())) {
                continue;
            }
            MenuItem item = menuItemRepository.findByIdWithDetails(req.getMenuItemId())
                    .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + req.getMenuItemId()));
            if (requireActive && !item.isActive()) {
                throw new BusinessException("Menu item is inactive and cannot be ordered: " + item.getName());
            }
            map.put(item.getId(), item);
        }
        return map;
    }

    private void applyPricingToOrder(Order order, PricingService.PricingResult pricing) {
        order.setGrossTotal(pricing.getGrossTotal());
        order.setItemDiscountTotal(pricing.getItemDiscountTotal());
        order.setSubTotal(pricing.getSubTotal());
        order.setBillDiscountType(pricing.getBillDiscountType());
        order.setBillDiscountValue(pricing.getBillDiscountValue());
        order.setBillDiscountAmount(pricing.getBillDiscountAmount());
        order.setServiceChargePercent(pricing.getServiceChargePercent());
        order.setServiceChargeAmount(pricing.getServiceChargeAmount());
        order.setGrandTotal(pricing.getGrandTotal());
        order.setTotalCost(pricing.getTotalCost());

        for (PricingService.PricedLine line : pricing.getLines()) {
            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .menuItem(line.getMenuItem())
                    .itemName(line.getItemName())
                    .portionName(line.getPortionName())
                    .modifiersSummary(line.getModifiersSummary())
                    .modifiersPrice(line.getModifiersPrice())
                    .modifiersCost(line.getModifiersCost())
                    .kitchenNote(line.getKitchenNote())
                    .recipeMultiplier(line.getRecipeMultiplier())
                    .unitPrice(line.getUnitPrice())
                    .unitCost(line.getUnitCost())
                    .quantity(line.getQuantity())
                    .lineSubtotal(line.getLineSubtotal())
                    .discountType(line.getDiscountType())
                    .discountValue(line.getDiscountValue())
                    .discountAmount(line.getDiscountAmount())
                    .lineTotal(line.getLineTotal())
                    .allocatedBillDiscount(line.getAllocatedBillDiscount())
                    .lineCost(line.getLineCost())
                    .build());
        }
    }

    private void applyPayments(Order order, List<PaymentRequest> paymentRequests) {
        if (paymentRequests == null || paymentRequests.isEmpty()) {
            throw new BusinessException("At least one payment is required");
        }

        LocalDateTime now = DateRangeUtil.now();
        BigDecimal grandTotal = order.getGrandTotal();
        boolean isSplit = paymentRequests.size() > 1;
        BigDecimal sum = MoneyUtil.ZERO;
        List<Payment> builtPayments = new ArrayList<>(paymentRequests.size());

        for (PaymentRequest req : paymentRequests) {
            if (req.getMethod() == null) {
                throw new BusinessException("Payment method is required for every payment leg");
            }
            BigDecimal legAmount;
            if (req.getAmount() != null) {
                legAmount = MoneyUtil.scale(req.getAmount());
            } else if (!isSplit) {
                legAmount = grandTotal;
            } else {
                throw new BusinessException("Amount is required for each leg of a split payment");
            }

            if (legAmount.compareTo(BigDecimal.ZERO) <= 0 && grandTotal.compareTo(BigDecimal.ZERO) > 0) {
                throw new BusinessException("Payment amount must be greater than 0");
            }

            BigDecimal amountTendered = null;
            BigDecimal changeAmount = null;
            String ref = null;

            if (req.getMethod() == PaymentMethod.CASH) {
                if (req.getAmountTendered() == null) {
                    throw new BusinessException("Amount tendered is required for cash payment");
                }
                amountTendered = MoneyUtil.scale(req.getAmountTendered());
                if (amountTendered.compareTo(legAmount) < 0) {
                    throw new BusinessException("Amount tendered (Rs. " + amountTendered
                            + ") is less than payment amount (Rs. " + legAmount + ")");
                }
                changeAmount = MoneyUtil.scale(amountTendered.subtract(legAmount));
            } else {
                String rawRef = (req.getReference() != null && !req.getReference().isBlank())
                        ? req.getReference()
                        : req.getCardReference();
                ref = trimOrNull(rawRef);
            }

            sum = MoneyUtil.scale(sum.add(legAmount));
            builtPayments.add(Payment.builder()
                    .order(order)
                    .method(req.getMethod())
                    .amount(legAmount)
                    .amountTendered(amountTendered)
                    .changeAmount(changeAmount)
                    .cardReference(ref)
                    .reference(ref)
                    .paidAt(now)
                    .build());
        }

        if (sum.compareTo(grandTotal) != 0) {
            throw new BusinessException("Sum of payment amounts (Rs. " + sum
                    + ") must equal grand total (Rs. " + grandTotal + ")");
        }

        order.getPayments().clear();
        order.getPayments().addAll(builtPayments);
        order.setStatus(OrderStatus.COMPLETED);
        order.setPaidAt(now);
    }

    private RestaurantTable resolveTable(OrderType orderType, Long tableId) {
        if (orderType != OrderType.DINE_IN || tableId == null) {
            return null;
        }
        RestaurantTable table = restaurantTableRepository.findById(tableId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found with id: " + tableId));
        if (!table.isActive()) {
            throw new BusinessException("Table is inactive: " + table.getName());
        }
        return table;
    }

    private String resolveTableNo(OrderType orderType, RestaurantTable table, String requestedTableNo) {
        if (orderType != OrderType.DINE_IN) {
            return null;
        }
        if (table != null) {
            return table.getName();
        }
        return trimOrNull(requestedTableNo);
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }
}
