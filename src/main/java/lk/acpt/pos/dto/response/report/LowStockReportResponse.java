package lk.acpt.pos.dto.response.report;

import lk.acpt.pos.enums.Unit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LowStockReportResponse {

    private List<LowStockIngredient> ingredients;
    private List<AffectedMenuItem> affectedItems;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LowStockIngredient {
        private Long id;
        private String name;
        private Unit unit;
        private BigDecimal currentStock;
        private BigDecimal reorderLevel;
        private BigDecimal shortage;
        private String status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AffectedMenuItem {
        private Long id;
        private String code;
        private String name;
        private String categoryName;
    }
}
