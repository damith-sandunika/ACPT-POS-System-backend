package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.IngredientRequest;
import lk.acpt.pos.dto.request.IngredientUpdateRequest;
import lk.acpt.pos.dto.request.StockAdjustmentRequest;
import lk.acpt.pos.dto.response.IngredientResponse;
import lk.acpt.pos.dto.response.StockMovementResponse;

import java.time.LocalDate;
import java.util.List;

public interface IngredientService {

    List<IngredientResponse> findAll(String search, Boolean active);

    IngredientResponse findById(Long id);

    IngredientResponse create(IngredientRequest request);

    IngredientResponse update(Long id, IngredientUpdateRequest request);

    IngredientResponse adjustStock(Long id, StockAdjustmentRequest request);

    List<StockMovementResponse> getMovements(Long id, LocalDate from, LocalDate to);
}
