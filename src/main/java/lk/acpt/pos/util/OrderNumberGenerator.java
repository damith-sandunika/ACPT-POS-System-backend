package lk.acpt.pos.util;

import lk.acpt.pos.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderNumberGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String KOT_PREFIX = "KOT-";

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

    public synchronized String nextKotNumber() {
        LocalDate today = DateRangeUtil.today();
        List<String> existing = orderRepository.findKotNumbersInRange(
                DateRangeUtil.startOfDay(today),
                DateRangeUtil.endOfDay(today)
        );
        int maxSeq = 0;
        for (String kot : existing) {
            if (kot != null && kot.startsWith(KOT_PREFIX)) {
                try {
                    int seq = Integer.parseInt(kot.substring(KOT_PREFIX.length()));
                    if (seq > maxSeq) {
                        maxSeq = seq;
                    }
                } catch (NumberFormatException ignored) {
                    // ignore non-numeric KOT numbers
                }
            }
        }
        return KOT_PREFIX + String.format("%03d", maxSeq + 1);
    }
}
