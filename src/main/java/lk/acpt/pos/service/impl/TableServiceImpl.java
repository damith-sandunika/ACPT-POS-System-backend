package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.TableRequest;
import lk.acpt.pos.dto.response.TableResponse;
import lk.acpt.pos.entity.Order;
import lk.acpt.pos.entity.RestaurantTable;
import lk.acpt.pos.enums.OrderStatus;
import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.exception.DuplicateResourceException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.exception.TableInUseException;
import lk.acpt.pos.repository.OrderRepository;
import lk.acpt.pos.repository.RestaurantTableRepository;
import lk.acpt.pos.service.TableService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TableServiceImpl implements TableService {

    private final RestaurantTableRepository tableRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TableResponse> findAll(Boolean active) {
        List<RestaurantTable> tables = (active == null)
                ? tableRepository.findAllByOrderByDisplayOrderAscNameAsc()
                : tableRepository.findByActiveOrderByDisplayOrderAscNameAsc(active);

        Map<Long, Order> activeOrdersByTableId = loadActiveOrdersByTableId();

        return tables.stream()
                .map(t -> toResponse(t, activeOrdersByTableId.get(t.getId())))
                .toList();
    }

    @Override
    @Transactional
    public TableResponse create(TableRequest request) {
        String name = request.getName().trim();
        if (tableRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Table already exists: " + name);
        }

        RestaurantTable table = RestaurantTable.builder()
                .name(name)
                .capacity(request.getCapacity())
                .area(trimOrNull(request.getArea()))
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() == null || request.getActive())
                .build();

        RestaurantTable saved = tableRepository.save(table);
        log.info("Created restaurant table: {}", saved.getName());
        return toResponse(saved, null);
    }

    @Override
    @Transactional
    public TableResponse update(Long id, TableRequest request) {
        RestaurantTable table = getTableOrThrow(id);
        String name = request.getName().trim();
        if (tableRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Table already exists: " + name);
        }

        table.setName(name);
        table.setCapacity(request.getCapacity());
        table.setArea(trimOrNull(request.getArea()));
        if (request.getDisplayOrder() != null) {
            table.setDisplayOrder(request.getDisplayOrder());
        }
        if (request.getActive() != null) {
            table.setActive(request.getActive());
        }

        RestaurantTable saved = tableRepository.save(table);
        log.info("Updated restaurant table: {}", saved.getName());
        Order activeOrder = loadActiveOrdersByTableId().get(saved.getId());
        return toResponse(saved, activeOrder);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        RestaurantTable table = getTableOrThrow(id);
        if (orderRepository.existsByRestaurantTableId(id)) {
            throw new TableInUseException("Cannot delete table '" + table.getName()
                    + "' because it is occupied or linked to existing orders. Deactivate it instead.");
        }
        tableRepository.delete(table);
        log.info("Deleted restaurant table: {}", table.getName());
    }

    private RestaurantTable getTableOrThrow(Long id) {
        return tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found with id: " + id));
    }

    private Map<Long, Order> loadActiveOrdersByTableId() {
        List<Order> pendingOrders = orderRepository
                .findByStatusAndOrderTypeAndRestaurantTableIsNotNullOrderByCreatedAtAsc(
                        OrderStatus.PENDING, OrderType.DINE_IN
                );
        Map<Long, Order> map = new LinkedHashMap<>();
        for (Order order : pendingOrders) {
            if (order.getRestaurantTable() != null) {
                map.putIfAbsent(order.getRestaurantTable().getId(), order);
            }
        }
        return map;
    }

    private TableResponse toResponse(RestaurantTable table, Order activeOrder) {
        return TableResponse.builder()
                .id(table.getId())
                .name(table.getName())
                .capacity(table.getCapacity())
                .area(table.getArea())
                .displayOrder(table.getDisplayOrder())
                .active(table.isActive())
                .occupied(activeOrder != null)
                .activeOrderId(activeOrder != null ? activeOrder.getId() : null)
                .activeOrderNo(activeOrder != null ? activeOrder.getOrderNo() : null)
                .activeOrderTotal(activeOrder != null ? activeOrder.getGrandTotal() : null)
                .occupiedSince(activeOrder != null ? activeOrder.getCreatedAt() : null)
                .build();
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }
}
