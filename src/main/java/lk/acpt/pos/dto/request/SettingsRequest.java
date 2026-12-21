package lk.acpt.pos.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SettingsRequest {

    @NotBlank(message = "Shop name is required")
    @Size(max = 100, message = "Shop name must be at most 100 characters")
    private String shopName;

    @NotBlank(message = "Shop address is required")
    @Size(max = 255, message = "Shop address must be at most 255 characters")
    private String shopAddress;

    @NotBlank(message = "Shop phone is required")
    @Size(max = 30, message = "Shop phone must be at most 30 characters")
    private String shopPhone;

    @Size(max = 255, message = "Receipt footer must be at most 255 characters")
    private String receiptFooter;

    @NotNull(message = "Service charge percent is required")
    @DecimalMin(value = "0.00", message = "Service charge percent must be at least 0")
    @DecimalMax(value = "100.00", message = "Service charge percent must be at most 100")
    private BigDecimal serviceChargePercent;

    @NotNull(message = "Max cashier discount percent is required")
    @DecimalMin(value = "0.00", message = "Max cashier discount percent must be at least 0")
    @DecimalMax(value = "100.00", message = "Max cashier discount percent must be at most 100")
    private BigDecimal maxCashierDiscountPercent;
}
