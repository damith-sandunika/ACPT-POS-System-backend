package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.IngredientRequest;
import lk.acpt.pos.dto.request.IngredientUpdateRequest;
import lk.acpt.pos.dto.request.StockAdjustmentRequest;
import lk.acpt.pos.dto.response.IngredientResponse;
import lk.acpt.pos.dto.response.StockMovementResponse;
import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.StockMovement;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.StockMovementType;
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.DuplicateResourceException;
import lk.acpt.pos.exception.InsufficientStockException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.mapper.IngredientMapper;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.StockMovementRepository;
import lk.acpt.pos.service.AuthService;
import lk.acpt.pos.service.IngredientService;
import lk.acpt.pos.util.DateRangeUtil;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngredientServiceImpl implements IngredientService {

    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository stockMovementRepository;
    private final IngredientMapper ingredientMapper;
    private final AuthService authService;

    @Override
    @Transactional(readOnly = true)
    public List<IngredientResponse> findAll(String search, Boolean active) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        return ingredientRepository.search(normalizedSearch, active).stream()
                .map(ingredientMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public IngredientResponse findById(Long id) {
        return ingredientMapper.toResponse(getIngredientOrThrow(id));
    }

    @Override
    @Transactional
    public IngredientResponse create(IngredientRequest request) {
        String name = request.getName().trim();
        if (ingredientRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Ingredient already exists: " + name);
        }

        BigDecimal openingStock = MoneyUtil.scaleStock(request.getCurrentStock());
        Ingredient ingredient = Ingredient.builder()
                .name(name)
                .unit(request.getUnit())
                .currentStock(openingStock)
                .reorderLevel(MoneyUtil.scaleStock(request.getReorderLevel()))
                .unitCost(MoneyUtil.scale(request.getUnitCost()))
                .active(request.getActive() == null || request.getActive())
                .build();

        Ingredient saved = ingredientRepository.save(ingredient);

        if (openingStock.compareTo(BigDecimal.ZERO) > 0) {
            User currentUser = authService.getCurrentUser();
            StockMovement movement = StockMovement.builder()
                    .ingredient(saved)
                    .type(StockMovementType.PURCHASE)
                    .quantityChange(openingStock)
                    .balanceAfter(openingStock)
                    .note("Opening stock")
                    .user(currentUser)
                    .build();
            stockMovementRepository.save(movement);
        }

        log.info("Created ingredient: {} ({} {})", saved.getName(), saved.getCurrentStock(), saved.getUnit());
        return ingredientMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public IngredientResponse update(Long id, IngredientUpdateRequest request) {
        Ingredient ingredient = getIngredientOrThrow(id);
        String name = request.getName().trim();
        if (ingredientRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Ingredient already exists: " + name);
        }

        ingredient.setName(name);
        ingredient.setUnit(request.getUnit());
        ingredient.setReorderLevel(MoneyUtil.scaleStock(request.getReorderLevel()));
        ingredient.setUnitCost(MoneyUtil.scale(request.getUnitCost()));
        if (request.getActive() != null) {
            ingredient.setActive(request.getActive());
        }

        Ingredient saved = ingredientRepository.save(ingredient);
        log.info("Updated ingredient: {}", saved.getName());
        return ingredientMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public IngredientResponse adjustStock(Long id, StockAdjustmentRequest request) {
        Ingredient ingredient = getIngredientOrThrow(id);
        StockMovementType type = request.getType();
        if (type != StockMovementType.PURCHASE
                && type != StockMovementType.WASTAGE
                && type != StockMovementType.CORRECTION) {
            throw new BusinessException("Adjustment type must be PURCHASE, WASTAGE, or CORRECTION");
        }

        BigDecimal qty = MoneyUtil.scaleStock(request.getQuantity());
        BigDecimal current = ingredient.getCurrentStock();
        BigDecimal newStock;
        BigDecimal change;

        switch (type) {
            case PURCHASE -> {
                if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessException("Purchase quantity must be greater than 0");
                }
                newStock = MoneyUtil.scaleStock(current.add(qty));
                change = qty;
            }
            case WASTAGE -> {
                if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessException("Wastage quantity must be greater than 0");
                }
                if (current.compareTo(qty) < 0) {
                    throw new InsufficientStockException("Not enough stock for wastage on " + ingredient.getName()
                            + " (have " + current + " " + ingredient.getUnit() + ")");
                }
                newStock = MoneyUtil.scaleStock(current.subtract(qty));
                change = qty.negate();
            }
            case CORRECTION -> {
                if (qty.compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException("Corrected stock cannot be negative");
                }
                newStock = qty;
                change = MoneyUtil.scaleStock(qty.subtract(current));
            }
            default -> throw new BusinessException("Unsupported adjustment type: " + type);
        }

        ingredient.setCurrentStock(newStock);
        Ingredient saved = ingredientRepository.save(ingredient);

        User currentUser = authService.getCurrentUser();
        StockMovement movement = StockMovement.builder()
                .ingredient(saved)
                .type(type)
                .quantityChange(change)
                .balanceAfter(newStock)
                .note(request.getNote().trim())
                .user(currentUser)
                .build();
        stockMovementRepository.save(movement);

        log.info("Stock adjusted for {}: type={}, change={}, balance={}",
                saved.getName(), type, change, newStock);
        return ingredientMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockMovementResponse> getMovements(Long id, LocalDate from, LocalDate to) {
        getIngredientOrThrow(id);
        LocalDateTime fromDt = (from != null) ? DateRangeUtil.startOfDay(from) : null;
        LocalDateTime toDt = (to != null) ? DateRangeUtil.endOfDay(to) : null;
        return stockMovementRepository.findByIngredientIdAndDateRange(id, fromDt, toDt).stream()
                .map(ingredientMapper::toMovementResponse)
                .toList();
    }

    private Ingredient getIngredientOrThrow(Long id) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ingredient not found with id: " + id));
    }
}
