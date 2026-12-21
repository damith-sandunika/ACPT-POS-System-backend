package lk.acpt.pos.mapper;

import lk.acpt.pos.dto.response.OrderItemResponse;
import lk.acpt.pos.dto.response.OrderResponse;
import lk.acpt.pos.dto.response.OrderSummaryResponse;
import lk.acpt.pos.dto.response.PaymentResponse;
import lk.acpt.pos.entity.Customer;
import lk.acpt.pos.entity.Order;
import lk.acpt.pos.entity.OrderItem;
import lk.acpt.pos.entity.Payment;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.PaymentMethod;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "tableId", expression = "java(order.getRestaurantTable() != null ? order.getRestaurantTable().getId() : null)")
    @Mapping(target = "payment", expression = "java(firstPayment(order))")
    OrderResponse toResponse(Order order);

    @Mapping(target = "menuItemId", source = "menuItem.id")
    OrderItemResponse toItemResponse(OrderItem item);

    PaymentResponse toPaymentResponse(Payment payment);

    OrderResponse.CustomerSnippet toCustomerSnippet(Customer customer);

    OrderResponse.CashierSnippet toCashierSnippet(User cashier);

    @Mapping(target = "customerName", expression = "java(order.getCustomer() != null ? order.getCustomer().getName() : null)")
    @Mapping(target = "cashierName", source = "cashier.fullName")
    @Mapping(target = "itemCount", expression = "java(order.getItems().stream().mapToInt(lk.acpt.pos.entity.OrderItem::getQuantity).sum())")
    @Mapping(target = "paymentMethod", expression = "java(resolvePaymentMethod(order))")
    OrderSummaryResponse toSummaryResponse(Order order);

    default PaymentResponse firstPayment(Order order) {
        List<Payment> payments = order.getPayments();
        if (payments == null || payments.isEmpty()) {
            return null;
        }
        return toPaymentResponse(payments.get(0));
    }

    default String resolvePaymentMethod(Order order) {
        List<Payment> payments = order.getPayments();
        if (payments == null || payments.isEmpty()) {
            return null;
        }
        Set<PaymentMethod> methods = payments.stream()
                .map(Payment::getMethod)
                .collect(Collectors.toSet());
        if (methods.size() == 1) {
            return methods.iterator().next().name();
        }
        return "SPLIT";
    }
}
