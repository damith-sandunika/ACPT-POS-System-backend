package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.MenuItemRequest;
import lk.acpt.pos.dto.request.StatusUpdateRequest;
import lk.acpt.pos.dto.response.MenuItemResponse;

import java.util.List;

public interface MenuItemService {

    List<MenuItemResponse> findAll(Long categoryId, String search, Boolean active);

    MenuItemResponse findById(Long id);

    MenuItemResponse create(MenuItemRequest request);

    MenuItemResponse update(Long id, MenuItemRequest request);

    MenuItemResponse updateStatus(Long id, StatusUpdateRequest request);
}
