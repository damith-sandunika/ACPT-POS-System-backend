package lk.acpt.pos.service.impl;

import jakarta.persistence.criteria.Predicate;
import lk.acpt.pos.dto.request.PurchaseCreateRequest;
import lk.acpt.pos.dto.request.PurchaseItemRequest;
import lk.acpt.pos.dto.request.PurchasePaymentUpdateRequest;
import lk.acpt.pos.dto.response.PageResponse;
import lk.acpt.pos.dto.response.PurchaseResponse;
import lk.acpt.pos.dto.response.PurchaseSummaryResponse;
import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.Purchase;
import lk.acpt.pos.entity.PurchaseItem;
import lk.acpt.pos.entity.StockMovement;
import lk.acpt.pos.entity.Supplier;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.PurchasePaymentStatus;
import lk.acpt.pos.enums.StockMovementType;
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.PurchaseRepository;
import lk.acpt.pos.repository.StockMovementRepository;
import lk.acpt.pos.repository.SupplierRepository;
import lk.acpt.pos.service.AuthService;
import lk.acpt.pos.service.PurchaseService;
import lk.acpt.pos.util.DateRangeUtil;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseServiceImpl implements PurchaseService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PurchaseRepository purchaseRepository;
    private final SupplierRepository supplierRepository;
    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository stockMovementRepository;
    private final AuthService authService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PurchaseSummaryResponse> findAll(
            Long supplierId,
            PurchasePaymentStatus paymentStatus,
            LocalDate from,
            LocalDate to,
            Pageable pageable
    ) {
        Specification<Purchase> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (supplierId != null) {
                predicates.add(cb.equal(root.get("supplier").get("id"), supplierId));
            }
            if (paymentStatus != null) {
                predicates.add(cb.equal(root.get("paymentStatus"), paymentStatus));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("purchaseDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("purchaseDate"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<PurchaseSummaryResponse> page = purchaseRepository.findAll(spec, pageable)
                .map(this::toSummaryResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseResponse findById(Long id) {
        Purchase purchase = purchaseRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found with id: " + id));
        return toResponse(purchase);
    }

    @Override
    @Transactional
    public PurchaseResponse create(PurchaseCreateRequest request) {
        User currentUser = authService.getCurrentUser();
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.getSupplierId()));

        String purchaseNo = nextPurchaseNumber();
        Purchase purchase = Purchase.builder()
                .purchaseNo(purchaseNo)
                .supplier(supplier)
                .invoiceNo(trimOrNull(request.getInvoiceNo()))
                .purchaseDate(request.getPurchaseDate())
                .notes(trimOrNull(request.getNotes()))
                .createdBy(currentUser)
                .build();

        BigDecimal totalAmount = MoneyUtil.ZERO;
        for (PurchaseItemRequest itemReq : request.getItems()) {
            Ingredient ingredient = ingredientRepository.findById(itemReq.getIngredientId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Ingredient not found with id: " + itemReq.getIngredientId()));

            BigDecimal qty = MoneyUtil.scaleStock(itemReq.getQuantity());
            BigDecimal unitCost = MoneyUtil.scale(itemReq.getUnitCost());
            BigDecimal lineTotal = MoneyUtil.scale(qty.multiply(unitCost));

            BigDecimal newStock = MoneyUtil.scaleStock(ingredient.getCurrentStock().add(qty));
            ingredient.setCurrentStock(newStock);
            ingredient.setUnitCost(unitCost);
            ingredientRepository.save(ingredient);

            stockMovementRepository.save(StockMovement.builder()
                    .ingredient(ingredient)
                    .type(StockMovementType.PURCHASE)
                    .quantityChange(qty)
                    .balanceAfter(newStock)
                    .reference(purchaseNo)
                    .note("Purchase " + purchaseNo + " (" + supplier.getName() + ")")
                    .user(currentUser)
                    .build());

            purchase.getItems().add(PurchaseItem.builder()
                    .purchase(purchase)
                    .ingredient(ingredient)
                    .quantity(qty)
                    .unitCost(unitCost)
                    .lineTotal(lineTotal)
                    .build());

            totalAmount = MoneyUtil.scale(totalAmount.add(lineTotal));
        }

        BigDecimal paidAmount = MoneyUtil.scale(request.getPaidAmount());
        if (paidAmount.compareTo(totalAmount) > 0) {
            throw new BusinessException("Paid amount (Rs. " + paidAmount
                    + ") cannot exceed total amount (Rs. " + totalAmount + ")");
        }

        purchase.setTotalAmount(totalAmount);
        purchase.setPaidAmount(paidAmount);
        purchase.setPaymentStatus(resolvePaymentStatus(paidAmount, totalAmount));

        Purchase saved = purchaseRepository.save(purchase);
        log.info("Created purchase {} for supplier {} (Rs. {}, status={})",
                saved.getPurchaseNo(), supplier.getName(), saved.getTotalAmount(), saved.getPaymentStatus());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PurchaseResponse addPayment(Long id, PurchasePaymentUpdateRequest request) {
        Purchase purchase = purchaseRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found with id: " + id));

        BigDecimal balanceDue = MoneyUtil.scale(purchase.getTotalAmount().subtract(purchase.getPaidAmount()));
        BigDecimal additional = MoneyUtil.scale(request.getAdditionalAmount());

        if (additional.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Additional payment amount must be greater than 0");
        }
        if (additional.compareTo(balanceDue) > 0) {
            throw new BusinessException("Additional payment (Rs. " + additional
                    + ") exceeds remaining balance due (Rs. " + balanceDue + ")");
        }

        BigDecimal newPaid = MoneyUtil.scale(purchase.getPaidAmount().add(additional));
        purchase.setPaidAmount(newPaid);
        purchase.setPaymentStatus(resolvePaymentStatus(newPaid, purchase.getTotalAmount()));

        Purchase saved = purchaseRepository.save(purchase);
        log.info("Recorded payment of Rs. {} on purchase {} (status={})",
                additional, saved.getPurchaseNo(), saved.getPaymentStatus());
        return toResponse(saved);
    }

    private synchronized String nextPurchaseNumber() {
        LocalDate today = DateRangeUtil.today();
        String prefix = "PUR-" + today.format(DATE_FORMATTER) + "-";
        int nextSeq = purchaseRepository.findTopByPurchaseNoStartingWithOrderByPurchaseNoDesc(prefix)
                .map(p -> Integer.parseInt(p.getPurchaseNo().substring(prefix.length())) + 1)
                .orElse(1);
        return prefix + String.format("%04d", nextSeq);
    }

    private PurchasePaymentStatus resolvePaymentStatus(BigDecimal paidAmount, BigDecimal totalAmount) {
        if (paidAmount.compareTo(totalAmount) >= 0) {
            return PurchasePaymentStatus.PAID;
        }
        if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            return PurchasePaymentStatus.PARTIAL;
        }
        return PurchasePaymentStatus.UNPAID;
    }

    private PurchaseSummaryResponse toSummaryResponse(Purchase p) {
        BigDecimal balanceDue = MoneyUtil.scale(p.getTotalAmount().subtract(p.getPaidAmount()));
        return PurchaseSummaryResponse.builder()
                .id(p.getId())
                .purchaseNo(p.getPurchaseNo())
                .supplierId(p.getSupplier().getId())
                .supplierName(p.getSupplier().getName())
                .invoiceNo(p.getInvoiceNo())
                .purchaseDate(p.getPurchaseDate())
                .itemCount(p.getItems() != null ? p.getItems().size() : 0)
                .totalAmount(p.getTotalAmount())
                .paidAmount(p.getPaidAmount())
                .balanceDue(balanceDue)
                .paymentStatus(p.getPaymentStatus())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private PurchaseResponse toResponse(Purchase p) {
        BigDecimal balanceDue = MoneyUtil.scale(p.getTotalAmount().subtract(p.getPaidAmount()));
        List<PurchaseResponse.PurchaseItemResponse> items = p.getItems() == null ? List.of() :
                p.getItems().stream()
                        .map(i -> PurchaseResponse.PurchaseItemResponse.builder()
                                .id(i.getId())
                                .ingredientId(i.getIngredient().getId())
                                .ingredientName(i.getIngredient().getName())
                                .unit(i.getIngredient().getUnit())
                                .quantity(i.getQuantity())
                                .unitCost(i.getUnitCost())
                                .lineTotal(i.getLineTotal())
                                .build())
                        .toList();

        return PurchaseResponse.builder()
                .id(p.getId())
                .purchaseNo(p.getPurchaseNo())
                .supplierId(p.getSupplier().getId())
                .supplierName(p.getSupplier().getName())
                .invoiceNo(p.getInvoiceNo())
                .purchaseDate(p.getPurchaseDate())
                .totalAmount(p.getTotalAmount())
                .paidAmount(p.getPaidAmount())
                .balanceDue(balanceDue)
                .paymentStatus(p.getPaymentStatus())
                .notes(p.getNotes())
                .createdByName(p.getCreatedBy().getFullName())
                .createdAt(p.getCreatedAt())
                .items(items)
                .build();
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }
}
