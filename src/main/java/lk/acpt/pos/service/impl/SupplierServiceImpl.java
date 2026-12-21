package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.StatusUpdateRequest;
import lk.acpt.pos.dto.request.SupplierRequest;
import lk.acpt.pos.dto.response.SupplierResponse;
import lk.acpt.pos.entity.Supplier;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.repository.PurchaseRepository;
import lk.acpt.pos.repository.SupplierRepository;
import lk.acpt.pos.service.SupplierService;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;
    private final PurchaseRepository purchaseRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SupplierResponse> findAll(String search, Boolean active) {
        String normalizedSearch = trimOrNull(search);
        return supplierRepository.search(normalizedSearch, active).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        Supplier supplier = Supplier.builder()
                .name(request.getName().trim())
                .phone(request.getPhone().trim())
                .email(trimOrNull(request.getEmail()))
                .address(trimOrNull(request.getAddress()))
                .notes(trimOrNull(request.getNotes()))
                .active(request.getActive() == null || request.getActive())
                .build();

        Supplier saved = supplierRepository.save(supplier);
        log.info("Created supplier: {}", saved.getName());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = getSupplierOrThrow(id);
        supplier.setName(request.getName().trim());
        supplier.setPhone(request.getPhone().trim());
        supplier.setEmail(trimOrNull(request.getEmail()));
        supplier.setAddress(trimOrNull(request.getAddress()));
        supplier.setNotes(trimOrNull(request.getNotes()));
        if (request.getActive() != null) {
            supplier.setActive(request.getActive());
        }

        Supplier saved = supplierRepository.save(supplier);
        log.info("Updated supplier: {}", saved.getName());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public SupplierResponse updateStatus(Long id, StatusUpdateRequest request) {
        Supplier supplier = getSupplierOrThrow(id);
        supplier.setActive(request.getActive());
        Supplier saved = supplierRepository.save(supplier);
        log.info("Updated supplier status: {} active={}", saved.getName(), saved.isActive());
        return toResponse(saved);
    }

    private Supplier getSupplierOrThrow(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));
    }

    private SupplierResponse toResponse(Supplier s) {
        long count = purchaseRepository.countBySupplierId(s.getId());
        BigDecimal totalPurchased = MoneyUtil.scale(purchaseRepository.sumTotalAmountBySupplierId(s.getId()));
        BigDecimal totalPaid = MoneyUtil.scale(purchaseRepository.sumPaidAmountBySupplierId(s.getId()));
        BigDecimal balanceDue = MoneyUtil.scale(totalPurchased.subtract(totalPaid));

        return SupplierResponse.builder()
                .id(s.getId())
                .name(s.getName())
                .phone(s.getPhone())
                .email(s.getEmail())
                .address(s.getAddress())
                .notes(s.getNotes())
                .active(s.isActive())
                .purchaseCount(count)
                .totalPurchased(totalPurchased)
                .balanceDue(balanceDue)
                .build();
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }
}
