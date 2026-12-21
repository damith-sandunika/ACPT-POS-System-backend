package lk.acpt.pos.service.impl;

import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.OrderItem;
import lk.acpt.pos.entity.RecipeItem;
import lk.acpt.pos.entity.StockMovement;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.StockMovementType;
import lk.acpt.pos.exception.InsufficientStockException;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.StockMovementRepository;
import lk.acpt.pos.service.StockService;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository stockMovementRepository;

    @Override
    @Transactional
    public void deductForOrder(String orderNo, List<OrderItem> items, User user) {
        Map<Ingredient, BigDecimal> required = aggregateRequirements(items);
        if (required.isEmpty()) {
            return;
        }

        validateSufficientStock(required);

        for (Map.Entry<Ingredient, BigDecimal> entry : required.entrySet()) {
            Ingredient ingredient = entry.getKey();
            BigDecimal qty = MoneyUtil.scaleStock(entry.getValue());
            BigDecimal newBalance = MoneyUtil.scaleStock(ingredient.getCurrentStock().subtract(qty));
            ingredient.setCurrentStock(newBalance);
            ingredientRepository.save(ingredient);

            stockMovementRepository.save(StockMovement.builder()
                    .ingredient(ingredient)
                    .type(StockMovementType.SALE)
                    .quantityChange(qty.negate())
                    .balanceAfter(newBalance)
                    .reference(orderNo)
                    .note("Order " + orderNo)
                    .user(user)
                    .build());
        }
        log.info("Deducted stock for order {}", orderNo);
    }

    @Override
    @Transactional
    public void restoreForOrder(String orderNo, List<OrderItem> items, String reason, User user) {
        Map<Ingredient, BigDecimal> toRestore = aggregateRequirements(items);
        if (toRestore.isEmpty()) {
            return;
        }

        for (Map.Entry<Ingredient, BigDecimal> entry : toRestore.entrySet()) {
            Ingredient ingredient = entry.getKey();
            BigDecimal qty = MoneyUtil.scaleStock(entry.getValue());
            BigDecimal newBalance = MoneyUtil.scaleStock(ingredient.getCurrentStock().add(qty));
            ingredient.setCurrentStock(newBalance);
            ingredientRepository.save(ingredient);

            stockMovementRepository.save(StockMovement.builder()
                    .ingredient(ingredient)
                    .type(StockMovementType.REVERSAL)
                    .quantityChange(qty)
                    .balanceAfter(newBalance)
                    .reference(orderNo)
                    .note(reason)
                    .user(user)
                    .build());
        }
        log.info("Restored stock for order {}: {}", orderNo, reason);
    }

    @Override
    @Transactional
    public void adjustForOrderUpdate(String orderNo, List<OrderItem> oldItems, List<OrderItem> newItems, User user) {
        Map<Ingredient, BigDecimal> oldReq = aggregateRequirements(oldItems);
        Map<Ingredient, BigDecimal> newReq = aggregateRequirements(newItems);

        Set<Ingredient> allIngredients = new LinkedHashSet<>();
        allIngredients.addAll(oldReq.keySet());
        allIngredients.addAll(newReq.keySet());

        Map<Ingredient, BigDecimal> additionalDeductions = new LinkedHashMap<>();
        for (Ingredient ingredient : allIngredients) {
            BigDecimal oldQty = oldReq.getOrDefault(ingredient, BigDecimal.ZERO);
            BigDecimal newQty = newReq.getOrDefault(ingredient, BigDecimal.ZERO);
            BigDecimal delta = MoneyUtil.scaleStock(newQty.subtract(oldQty));
            if (delta.compareTo(BigDecimal.ZERO) > 0) {
                additionalDeductions.put(ingredient, delta);
            }
        }

        validateSufficientStock(additionalDeductions);

        for (Ingredient ingredient : allIngredients) {
            BigDecimal oldQty = oldReq.getOrDefault(ingredient, BigDecimal.ZERO);
            BigDecimal newQty = newReq.getOrDefault(ingredient, BigDecimal.ZERO);
            BigDecimal delta = MoneyUtil.scaleStock(newQty.subtract(oldQty));
            int cmp = delta.compareTo(BigDecimal.ZERO);
            if (cmp == 0) {
                continue;
            }
            if (cmp > 0) {
                BigDecimal newBalance = MoneyUtil.scaleStock(ingredient.getCurrentStock().subtract(delta));
                ingredient.setCurrentStock(newBalance);
                ingredientRepository.save(ingredient);

                stockMovementRepository.save(StockMovement.builder()
                        .ingredient(ingredient)
                        .type(StockMovementType.SALE)
                        .quantityChange(delta.negate())
                        .balanceAfter(newBalance)
                        .reference(orderNo)
                        .note("Order updated: " + orderNo)
                        .user(user)
                        .build());
            } else {
                BigDecimal restoreQty = delta.abs();
                BigDecimal newBalance = MoneyUtil.scaleStock(ingredient.getCurrentStock().add(restoreQty));
                ingredient.setCurrentStock(newBalance);
                ingredientRepository.save(ingredient);

                stockMovementRepository.save(StockMovement.builder()
                        .ingredient(ingredient)
                        .type(StockMovementType.REVERSAL)
                        .quantityChange(restoreQty)
                        .balanceAfter(newBalance)
                        .reference(orderNo)
                        .note("Order updated: " + orderNo)
                        .user(user)
                        .build());
            }
        }
        log.info("Adjusted stock for updated order {}", orderNo);
    }

    private Map<Ingredient, BigDecimal> aggregateRequirements(List<OrderItem> items) {
        Map<Ingredient, BigDecimal> map = new LinkedHashMap<>();
        if (items == null) {
            return map;
        }
        for (OrderItem orderItem : items) {
            if (orderItem.getMenuItem() == null || orderItem.getMenuItem().getRecipeItems() == null) {
                continue;
            }
            BigDecimal multiplier = orderItem.getRecipeMultiplier() != null
                    ? orderItem.getRecipeMultiplier() : BigDecimal.ONE;
            BigDecimal orderQty = multiplier.multiply(BigDecimal.valueOf(orderItem.getQuantity()));
            for (RecipeItem recipeItem : orderItem.getMenuItem().getRecipeItems()) {
                Ingredient ingredient = recipeItem.getIngredient();
                BigDecimal needed = MoneyUtil.scaleStock(recipeItem.getQuantity().multiply(orderQty));
                map.merge(ingredient, needed, (a, b) -> MoneyUtil.scaleStock(a.add(b)));
            }
        }
        return map;
    }

    private void validateSufficientStock(Map<Ingredient, BigDecimal> required) {
        List<String> shortages = new ArrayList<>();
        for (Map.Entry<Ingredient, BigDecimal> entry : required.entrySet()) {
            Ingredient ingredient = entry.getKey();
            BigDecimal needed = MoneyUtil.scaleStock(entry.getValue());
            BigDecimal available = MoneyUtil.scaleStock(ingredient.getCurrentStock());
            if (available.compareTo(needed) < 0) {
                shortages.add(ingredient.getName() + " (need " + needed + " " + ingredient.getUnit()
                        + ", have " + available + " " + ingredient.getUnit() + ")");
            }
        }
        if (!shortages.isEmpty()) {
            throw new InsufficientStockException("Not enough stock for: " + String.join(", ", shortages));
        }
    }
}
