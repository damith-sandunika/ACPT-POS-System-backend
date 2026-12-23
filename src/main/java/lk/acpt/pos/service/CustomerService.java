package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.CustomerRequest;
import lk.acpt.pos.dto.response.CustomerResponse;
import lk.acpt.pos.dto.response.OrderSummaryResponse;
import lk.acpt.pos.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CustomerService {

    PageResponse<CustomerResponse> findAll(String search, Pageable pageable);

    CustomerResponse findById(Long id);

    CustomerResponse create(CustomerRequest request);

    CustomerResponse update(Long id, CustomerRequest request);

    PageResponse<OrderSummaryResponse> getCustomerOrders(Long id, Pageable pageable);
}
