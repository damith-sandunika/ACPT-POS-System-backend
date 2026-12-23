package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.CustomerRequest;
import lk.acpt.pos.dto.response.CustomerResponse;
import lk.acpt.pos.dto.response.OrderSummaryResponse;
import lk.acpt.pos.dto.response.PageResponse;
import lk.acpt.pos.entity.Customer;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.exception.DuplicateResourceException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.mapper.CustomerMapper;
import lk.acpt.pos.mapper.OrderMapper;
import lk.acpt.pos.repository.CustomerRepository;
import lk.acpt.pos.repository.OrderRepository;
import lk.acpt.pos.service.CustomerService;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final CustomerMapper customerMapper;
    private final OrderMapper orderMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> findAll(String search, Pageable pageable) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        Page<CustomerResponse> page = customerRepository.search(normalizedSearch, pageable)
                .map(this::toEnrichedResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        return toEnrichedResponse(getCustomerOrThrow(id));
    }

    @Override
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        String phone = request.getPhone().trim();
        if (customerRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("Customer already exists with phone: " + phone);
        }

        Customer customer = customerMapper.toEntity(request);
        normalize(customer);
        Customer saved = customerRepository.save(customer);
        log.info("Created customer: {} ({})", saved.getName(), saved.getPhone());
        return customerMapper.toResponse(saved, 0L, MoneyUtil.ZERO);
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = getCustomerOrThrow(id);
        String phone = request.getPhone().trim();
        if (customerRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new DuplicateResourceException("Customer already exists with phone: " + phone);
        }

        customerMapper.updateEntity(request, customer);
        normalize(customer);
        Customer saved = customerRepository.save(customer);
        log.info("Updated customer: {} ({})", saved.getName(), saved.getPhone());
        return toEnrichedResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getCustomerOrders(Long id, Pageable pageable) {
        getCustomerOrThrow(id);
        Page<OrderSummaryResponse> page = orderRepository.findByCustomerId(id, pageable)
                .map(orderMapper::toSummaryResponse);
        return PageResponse.from(page);
    }

    private CustomerResponse toEnrichedResponse(Customer customer) {
        long orderCount = orderRepository.countByCustomerIdAndStatus(customer.getId(), OrderStatus.COMPLETED);
        BigDecimal totalSpent = MoneyUtil.scale(
                orderRepository.sumGrandTotalByCustomerIdAndStatus(customer.getId(), OrderStatus.COMPLETED)
        );
        return customerMapper.toResponse(customer, orderCount, totalSpent);
    }

    private void normalize(Customer customer) {
        customer.setName(customer.getName().trim());
        customer.setPhone(customer.getPhone().trim());
        customer.setEmail(customer.getEmail() != null && !customer.getEmail().isBlank() ? customer.getEmail().trim() : null);
        customer.setAddress(customer.getAddress() != null && !customer.getAddress().isBlank() ? customer.getAddress().trim() : null);
        customer.setNotes(customer.getNotes() != null && !customer.getNotes().isBlank() ? customer.getNotes().trim() : null);
    }

    private Customer getCustomerOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }
}
