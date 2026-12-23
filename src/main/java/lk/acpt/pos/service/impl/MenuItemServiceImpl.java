package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.MenuItemModifierRequest;
import lk.acpt.pos.dto.request.MenuItemPortionRequest;
import lk.acpt.pos.dto.request.MenuItemRequest;
import lk.acpt.pos.dto.request.RecipeItemRequest;
import lk.acpt.pos.dto.request.StatusUpdateRequest;
import lk.acpt.pos.dto.response.MenuItemResponse;
import lk.acpt.pos.entity.Category;
import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.MenuItemModifier;
import lk.acpt.pos.entity.MenuItemPortion;
import lk.acpt.pos.entity.RecipeItem;
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.DuplicateResourceException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.mapper.MenuItemMapper;
import lk.acpt.pos.repository.CategoryRepository;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.MenuItemRepository;
import lk.acpt.pos.service.MenuItemService;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class MenuItemServiceImpl implements MenuItemService {

    private final MenuItemRepository menuItemRepository;
    private final CategoryRepository categoryRepository;
    private final IngredientRepository ingredientRepository;
    private final MenuItemMapper menuItemMapper;

    @Override
    @Transactional(readOnly = true)
    public List<MenuItemResponse> findAll(Long categoryId, String search, Boolean active) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        return menuItemRepository.searchWithDetails(categoryId, normalizedSearch, active).stream()
                .map(this::toEnrichedResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MenuItemResponse findById(Long id) {
        MenuItem item = menuItemRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + id));
        return toEnrichedResponse(item);
    }

    @Override
    @Transactional
    public MenuItemResponse create(MenuItemRequest request) {
        String code = request.getCode().trim().toUpperCase();
        if (menuItemRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Menu item code already exists: " + code);
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        MenuItem item = MenuItem.builder()
                .code(code)
                .name(request.getName().trim())
                .category(category)
                .sellingPrice(MoneyUtil.scale(request.getSellingPrice()))
                .costPrice(MoneyUtil.scale(request.getCostPrice()))
                .imageUrl(request.getImageUrl() != null && !request.getImageUrl().isBlank() ? request.getImageUrl().trim() : null)
                .active(request.getActive() == null || request.getActive())
                .build();

        applyRecipe(item, request.getRecipe());
        applyPortions(item, request.getPortions());
        applyModifiers(item, request.getModifiers());
        MenuItem saved = menuItemRepository.save(item);
        log.info("Created menu item: {} ({})", saved.getName(), saved.getCode());
        return toEnrichedResponse(saved);
    }

    @Override
    @Transactional
    public MenuItemResponse update(Long id, MenuItemRequest request) {
        MenuItem item = menuItemRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + id));

        String code = request.getCode().trim().toUpperCase();
        if (menuItemRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new DuplicateResourceException("Menu item code already exists: " + code);
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        item.setCode(code);
        item.setName(request.getName().trim());
        item.setCategory(category);
        item.setSellingPrice(MoneyUtil.scale(request.getSellingPrice()));
        item.setCostPrice(MoneyUtil.scale(request.getCostPrice()));
        item.setImageUrl(request.getImageUrl() != null && !request.getImageUrl().isBlank() ? request.getImageUrl().trim() : null);
        if (request.getActive() != null) {
            item.setActive(request.getActive());
        }

        item.getRecipeItems().clear();
        menuItemRepository.flush();
        applyRecipe(item, request.getRecipe());
        if (request.getPortions() != null) {
            syncPortions(item, request.getPortions());
        }
        if (request.getModifiers() != null) {
            syncModifiers(item, request.getModifiers());
        }

        MenuItem saved = menuItemRepository.save(item);
        log.info("Updated menu item: {} ({})", saved.getName(), saved.getCode());
        return toEnrichedResponse(saved);
    }

    @Override
    @Transactional
    public MenuItemResponse updateStatus(Long id, StatusUpdateRequest request) {
        MenuItem item = menuItemRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found with id: " + id));
        item.setActive(request.getActive());
        MenuItem saved = menuItemRepository.save(item);
        log.info("Updated menu item status: {} active={}", saved.getCode(), saved.isActive());
        return toEnrichedResponse(saved);
    }

    private void applyRecipe(MenuItem item, List<RecipeItemRequest> recipeRequests) {
        if (recipeRequests == null || recipeRequests.isEmpty()) {
            return;
        }
        Set<Long> seenIngredients = new HashSet<>();
        for (RecipeItemRequest req : recipeRequests) {
            if (!seenIngredients.add(req.getIngredientId())) {
                throw new BusinessException("Duplicate ingredient in recipe: id=" + req.getIngredientId());
            }
            Ingredient ingredient = ingredientRepository.findById(req.getIngredientId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ingredient not found with id: " + req.getIngredientId()));
            RecipeItem recipeItem = RecipeItem.builder()
                    .menuItem(item)
                    .ingredient(ingredient)
                    .quantity(MoneyUtil.scaleStock(req.getQuantity()))
                    .build();
            item.getRecipeItems().add(recipeItem);
        }
    }

    private MenuItemResponse toEnrichedResponse(MenuItem item) {
        MenuItemResponse response = menuItemMapper.toResponse(item);
        boolean available = item.isActive() && item.getRecipeItems().stream()
                .allMatch(r -> r.getIngredient().getCurrentStock().compareTo(r.getQuantity()) >= 0);
        BigDecimal suggestedCost = item.getRecipeItems().stream()
                .map(r -> r.getQuantity().multiply(r.getIngredient().getUnitCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        response.setAvailable(available);
        response.setSuggestedCost(MoneyUtil.scale(suggestedCost));
        return response;
    }

    private void applyPortions(MenuItem item, List<MenuItemPortionRequest> portionRequests) {
        if (portionRequests == null || portionRequests.isEmpty()) {
            return;
        }
        int order = 0;
        for (MenuItemPortionRequest req : portionRequests) {
            item.getPortions().add(MenuItemPortion.builder()
                    .menuItem(item)
                    .name(req.getName().trim())
                    .sellingPrice(MoneyUtil.scale(req.getSellingPrice()))
                    .costPrice(MoneyUtil.scale(req.getCostPrice()))
                    .recipeMultiplier(req.getRecipeMultiplier() != null
                            ? MoneyUtil.scaleStock(req.getRecipeMultiplier())
                            : new BigDecimal("1.000"))
                    .displayOrder(req.getDisplayOrder() != null ? req.getDisplayOrder() : order)
                    .active(req.getActive() == null || req.getActive())
                    .build());
            order++;
        }
    }

    private void syncPortions(MenuItem item, List<MenuItemPortionRequest> portionRequests) {
        Map<Long, MenuItemPortion> existingById = new HashMap<>();
        for (MenuItemPortion p : item.getPortions()) {
            if (p.getId() != null) {
                existingById.put(p.getId(), p);
            }
        }
        Set<Long> retainedIds = new HashSet<>();
        int order = 0;
        for (MenuItemPortionRequest req : portionRequests) {
            MenuItemPortion target = (req.getId() != null) ? existingById.get(req.getId()) : null;
            BigDecimal multiplier = req.getRecipeMultiplier() != null
                    ? MoneyUtil.scaleStock(req.getRecipeMultiplier())
                    : new BigDecimal("1.000");
            int displayOrder = req.getDisplayOrder() != null ? req.getDisplayOrder() : order;
            boolean active = req.getActive() == null || req.getActive();
            if (target != null) {
                target.setName(req.getName().trim());
                target.setSellingPrice(MoneyUtil.scale(req.getSellingPrice()));
                target.setCostPrice(MoneyUtil.scale(req.getCostPrice()));
                target.setRecipeMultiplier(multiplier);
                target.setDisplayOrder(displayOrder);
                target.setActive(active);
                retainedIds.add(target.getId());
            } else {
                item.getPortions().add(MenuItemPortion.builder()
                        .menuItem(item)
                        .name(req.getName().trim())
                        .sellingPrice(MoneyUtil.scale(req.getSellingPrice()))
                        .costPrice(MoneyUtil.scale(req.getCostPrice()))
                        .recipeMultiplier(multiplier)
                        .displayOrder(displayOrder)
                        .active(active)
                        .build());
            }
            order++;
        }
        item.getPortions().removeIf(p -> p.getId() != null && !retainedIds.contains(p.getId()));
    }

    private void applyModifiers(MenuItem item, List<MenuItemModifierRequest> modifierRequests) {
        if (modifierRequests == null || modifierRequests.isEmpty()) {
            return;
        }
        for (MenuItemModifierRequest req : modifierRequests) {
            item.getModifiers().add(MenuItemModifier.builder()
                    .menuItem(item)
                    .name(req.getName().trim())
                    .price(MoneyUtil.scale(req.getPrice()))
                    .cost(MoneyUtil.scale(req.getCost()))
                    .active(req.getActive() == null || req.getActive())
                    .build());
        }
    }

    private void syncModifiers(MenuItem item, List<MenuItemModifierRequest> modifierRequests) {
        Map<Long, MenuItemModifier> existingById = new HashMap<>();
        for (MenuItemModifier m : item.getModifiers()) {
            if (m.getId() != null) {
                existingById.put(m.getId(), m);
            }
        }
        Set<Long> retainedIds = new HashSet<>();
        for (MenuItemModifierRequest req : modifierRequests) {
            MenuItemModifier target = (req.getId() != null) ? existingById.get(req.getId()) : null;
            boolean active = req.getActive() == null || req.getActive();
            if (target != null) {
                target.setName(req.getName().trim());
                target.setPrice(MoneyUtil.scale(req.getPrice()));
                target.setCost(MoneyUtil.scale(req.getCost()));
                target.setActive(active);
                retainedIds.add(target.getId());
            } else {
                item.getModifiers().add(MenuItemModifier.builder()
                        .menuItem(item)
                        .name(req.getName().trim())
                        .price(MoneyUtil.scale(req.getPrice()))
                        .cost(MoneyUtil.scale(req.getCost()))
                        .active(active)
                        .build());
            }
        }
        item.getModifiers().removeIf(m -> m.getId() != null && !retainedIds.contains(m.getId()));
    }
}
