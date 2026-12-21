package lk.acpt.pos.mapper;

import lk.acpt.pos.dto.request.CustomerRequest;
import lk.acpt.pos.dto.response.CustomerResponse;
import lk.acpt.pos.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    @Mapping(target = "orderCount", source = "orderCount")
    @Mapping(target = "totalSpent", source = "totalSpent")
    CustomerResponse toResponse(Customer customer, long orderCount, BigDecimal totalSpent);

    Customer toEntity(CustomerRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(CustomerRequest request, @MappingTarget Customer customer);
}
