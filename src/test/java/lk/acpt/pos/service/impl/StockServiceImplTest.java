package lk.acpt.pos.service.impl;

import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.OrderItem;
import lk.acpt.pos.entity.RecipeItem;
import lk.acpt.pos.entity.StockMovement;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.Role;
import lk.acpt.pos.enums.StockMovementType;
import lk.acpt.pos.enums.Unit;
import lk.acpt.pos.exception.InsufficientStockException;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.StockMovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

    @Mock
    private IngredientRepository ingredientRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @InjectMocks
    private StockServiceImpl stockService;

    private User cashier;
    private Ingredient chicken;
    private Ingredient roti;
    private MenuItem chickenKottu;

    @BeforeEach
    void setUp() {
        cashier = User.builder()
                .fullName("Nimal")
                .username("cashier")
                .role(Role.CASHIER)
                .build();
        cashier.setId(2L);

        chicken = Ingredient.builder()
                .name("Chicken")
                .unit(Unit.KG)
                .currentStock(new BigDecimal("1.000"))
                .reorderLevel(new BigDecimal("0.500"))
                .unitCost(new BigDecimal("1600.00"))
                .active(true)
                .build();
        chicken.setId(10L);

        roti = Ingredient.builder()
                .name("Godamba Roti")
                .unit(Unit.PCS)
                .currentStock(new BigDecimal("10.000"))
                .reorderLevel(new BigDecimal("5.000"))
                .unitCost(new BigDecimal("60.00"))
                .active(true)
                .build();
        roti.setId(11L);

        chickenKottu = MenuItem.builder()
                .code("KOT-CHK")
                .name("Chicken Kottu")
                .sellingPrice(new BigDecimal("1200.00"))
                .costPrice(new BigDecimal("700.00"))
                .active(true)
                .build();
        chickenKottu.setId(1L);
        chickenKottu.setRecipeItems(List.of(
                RecipeItem.builder().menuItem(chickenKottu).ingredient(chicken).quantity(new BigDecimal("0.150")).build(),
                RecipeItem.builder().menuItem(chickenKottu).ingredient(roti).quantity(new BigDecimal("2.000")).build()
        ));
    }

    @Test
    void deductForOrder_reducesStockAndLogsSaleMovements() {
        OrderItem item = OrderItem.builder().menuItem(chickenKottu).quantity(2).build();

        stockService.deductForOrder("ORD-20261221-0001", List.of(item), cashier);

        assertThat(chicken.getCurrentStock()).isEqualByComparingTo("0.700");
        assertThat(roti.getCurrentStock()).isEqualByComparingTo("6.000");

        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository, times(2)).save(captor.capture());

        List<StockMovement> movements = captor.getAllValues();
        assertThat(movements).allSatisfy(m -> {
            assertThat(m.getType()).isEqualTo(StockMovementType.SALE);
            assertThat(m.getReference()).isEqualTo("ORD-20261221-0001");
            assertThat(m.getQuantityChange()).isNegative();
        });
    }

    @Test
    void restoreForOrder_addsStockBackAndLogsReversalMovements() {
        OrderItem item = OrderItem.builder().menuItem(chickenKottu).quantity(2).build();

        stockService.restoreForOrder("ORD-20261221-0001", List.of(item), "Cancelled: Customer left", cashier);

        assertThat(chicken.getCurrentStock()).isEqualByComparingTo("1.300");
        assertThat(roti.getCurrentStock()).isEqualByComparingTo("14.000");

        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepository, times(2)).save(captor.capture());

        assertThat(captor.getAllValues()).allSatisfy(m -> {
            assertThat(m.getType()).isEqualTo(StockMovementType.REVERSAL);
            assertThat(m.getQuantityChange()).isPositive();
            assertThat(m.getNote()).isEqualTo("Cancelled: Customer left");
        });
    }

    @Test
    void deductForOrder_whenInsufficientStock_throwsAndDoesNotModifyStock() {
        chicken.setCurrentStock(new BigDecimal("0.200"));
        OrderItem item = OrderItem.builder().menuItem(chickenKottu).quantity(2).build();

        assertThatThrownBy(() -> stockService.deductForOrder("ORD-20261221-0002", List.of(item), cashier))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Chicken")
                .hasMessageContaining("0.300 KG")
                .hasMessageContaining("0.200 KG");

        assertThat(chicken.getCurrentStock()).isEqualByComparingTo("0.200");
        assertThat(roti.getCurrentStock()).isEqualByComparingTo("10.000");
        verify(ingredientRepository, never()).save(any());
        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void adjustForOrderUpdate_deductsOrRestoresOnlyDelta() {
        OrderItem oldItem = OrderItem.builder().menuItem(chickenKottu).quantity(2).build();
        OrderItem newItem = OrderItem.builder().menuItem(chickenKottu).quantity(3).build();

        stockService.adjustForOrderUpdate("ORD-20261221-0003", List.of(oldItem), List.of(newItem), cashier);

        // Delta is +1 portion: -0.150 KG chicken, -2.000 PCS roti
        assertThat(chicken.getCurrentStock()).isEqualByComparingTo("0.850");
        assertThat(roti.getCurrentStock()).isEqualByComparingTo("8.000");
        verify(stockMovementRepository, times(2)).save(any(StockMovement.class));
    }
}
