package lk.acpt.pos.util;

import lk.acpt.pos.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Component
@RequiredArgsConstructor
public class OrderNumberGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderRepository orderRepository;

    public synchronized String nextOrderNumber() {
        LocalDate today = DateRangeUtil.today();
        String prefix = "ORD-" + today.format(DATE_FORMATTER) + "-";
        int nextSeq = orderRepository.findTopByOrderNoStartingWithOrderByOrderNoDesc(prefix)
                .map(order -> {
                    String orderNo = order.getOrderNo();
                    String suffix = orderNo.substring(prefix.length());
                    return Integer.parseInt(suffix) + 1;
                })
                .orElse(1);
        return prefix + String.format("%04d", nextSeq);
    }
}
