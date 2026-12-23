package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.CategoryRequest;
import lk.acpt.pos.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {

    List<CategoryResponse> findAll(Boolean active);

    CategoryResponse findById(Long id);

    CategoryResponse create(CategoryRequest request);

    CategoryResponse update(Long id, CategoryRequest request);

    void delete(Long id);
}
