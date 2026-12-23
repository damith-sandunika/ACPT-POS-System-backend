package lk.acpt.pos.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TableResponse {
    private Long id;
    private String name;
    private int capacity;
    private String area;
    private int displayOrder;
    private boolean active;
    private boolean occupied;
    private Long activeOrderId;
    private String activeOrderNo;
    private BigDecimal activeOrderTotal;
    private LocalDateTime occupiedSince;
}
