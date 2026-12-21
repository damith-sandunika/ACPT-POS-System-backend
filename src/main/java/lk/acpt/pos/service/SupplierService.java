package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.StatusUpdateRequest;
import lk.acpt.pos.dto.request.SupplierRequest;
import lk.acpt.pos.dto.response.SupplierResponse;

import java.util.List;

public interface SupplierService {

    List<SupplierResponse> findAll(String search, Boolean active);

    SupplierResponse create(SupplierRequest request);

    SupplierResponse update(Long id, SupplierRequest request);

    SupplierResponse updateStatus(Long id, StatusUpdateRequest request);
}
