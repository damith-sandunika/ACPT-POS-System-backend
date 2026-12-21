package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.CategoryRequest;
import lk.acpt.pos.dto.response.CategoryResponse;
import lk.acpt.pos.entity.Category;
import lk.acpt.pos.exception.CategoryInUseException;
import lk.acpt.pos.exception.DuplicateResourceException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.mapper.CategoryMapper;
import lk.acpt.pos.repository.CategoryRepository;
import lk.acpt.pos.repository.MenuItemRepository;
import lk.acpt.pos.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final CategoryMapper categoryMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll(Boolean active) {
        List<Category> categories = (active == null)
                ? categoryRepository.findAllByOrderByDisplayOrderAscNameAsc()
                : categoryRepository.findByActiveOrderByDisplayOrderAscNameAsc(active);
        return categories.stream()
                .map(c -> categoryMapper.toResponse(c, menuItemRepository.countByCategoryId(c.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        Category category = getCategoryOrThrow(id);
        return categoryMapper.toResponse(category, menuItemRepository.countByCategoryId(category.getId()));
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists: " + name);
        }

        Category category = Category.builder()
                .name(name)
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() == null || request.getActive())
                .build();

        Category saved = categoryRepository.save(category);
        log.info("Created category: {}", saved.getName());
        return categoryMapper.toResponse(saved, 0L);
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getCategoryOrThrow(id);
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Category already exists: " + name);
        }

        category.setName(name);
        if (request.getDisplayOrder() != null) {
            category.setDisplayOrder(request.getDisplayOrder());
        }
        if (request.getActive() != null) {
            category.setActive(request.getActive());
        }

        Category saved = categoryRepository.save(category);
        log.info("Updated category: {}", saved.getName());
        return categoryMapper.toResponse(saved, menuItemRepository.countByCategoryId(saved.getId()));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category category = getCategoryOrThrow(id);
        long itemCount = menuItemRepository.countByCategoryId(id);
        if (itemCount > 0) {
            throw new CategoryInUseException("Cannot delete category '" + category.getName()
                    + "' because it has " + itemCount + " menu item(s). Deactivate it instead.");
        }
        categoryRepository.delete(category);
        log.info("Deleted category: {}", category.getName());
    }

    private Category getCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }
}
