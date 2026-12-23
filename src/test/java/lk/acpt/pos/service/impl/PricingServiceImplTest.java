package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.OrderCreateRequest;
import lk.acpt.pos.dto.request.OrderItemRequest;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.MenuItemModifier;
import lk.acpt.pos.entity.MenuItemPortion;
import lk.acpt.pos.entity.Settings;
import lk.acpt.pos.enums.DiscountType;
import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.enums.Role;
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.DiscountLimitExceededException;
import lk.acpt.pos.service.PricingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingServiceImplTest {

    private PricingServiceImpl pricingService;
    private Settings settings;
    private MenuItem chickenKottu;
    private MenuItem eggFriedRice;
    private MenuItem cocaCola;
    private Map<Long, MenuItem> menuItems;

    @BeforeEach
    void setUp() {
        pricingService = new PricingServiceImpl();
        settings = Settings.builder()
                .id(1L)
                .serviceChargePercent(new BigDecimal("10.00"))
                .maxCashierDiscountPercent(new BigDecimal("20.00"))
                .build();

        chickenKottu = MenuItem.builder()
                .code("KOT-CHK")
                .name("Chicken Kottu")
                .sellingPrice(new BigDecimal("1200.00"))
                .costPrice(new BigDecimal("700.00"))
                .active(true)
                .build();
        chickenKottu.setId(1L);

        eggFriedRice = MenuItem.builder()
                .code("FR-EGG")
                .name("Egg Fried Rice")
                .sellingPrice(new BigDecimal("950.00"))
                .costPrice(new BigDecimal("500.00"))
                .active(true)
                .build();
        eggFriedRice.setId(2L);

        cocaCola = MenuItem.builder()
                .code("BEV-COK")
                .name("Coca-Cola 400ml")
                .sellingPrice(new BigDecimal("250.00"))
                .costPrice(new BigDecimal("170.00"))
                .active(true)
                .build();
        cocaCola.setId(3L);

        menuItems = Map.of(
                1L, chickenKottu,
                2L, eggFriedRice,
                3L, cocaCola
        );
    }

    @Test
    void workedExampleFromSpec_matchesExactTotalsAndAllocation() {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .orderType(OrderType.DINE_IN)
                .tableNo("5")
                .items(List.of(
                        OrderItemRequest.builder()
                                .menuItemId(1L)
                                .quantity(2)
                                .discountType(DiscountType.PERCENTAGE)
                                .discountValue(new BigDecimal("10"))
                                .build(),
                        OrderItemRequest.builder().menuItemId(2L).quantity(1).build(),
                        OrderItemRequest.builder().menuItemId(3L).quantity(2).build()
                ))
                .billDiscountType(DiscountType.FIXED)
                .billDiscountValue(new BigDecimal("110"))
                .applyServiceCharge(true)
                .build();

        PricingService.PricingResult result = pricingService.calculate(request, menuItems, settings, Role.CASHIER);

        assertThat(result.getGrossTotal()).isEqualByComparingTo("3850.00");
        assertThat(result.getItemDiscountTotal()).isEqualByComparingTo("240.00");
        assertThat(result.getSubTotal()).isEqualByComparingTo("3610.00");
        assertThat(result.getBillDiscountAmount()).isEqualByComparingTo("110.00");
        assertThat(result.getNetAmount()).isEqualByComparingTo("3500.00");
        assertThat(result.getServiceChargePercent()).isEqualByComparingTo("10.00");
        assertThat(result.getServiceChargeAmount()).isEqualByComparingTo("350.00");
        assertThat(result.getGrandTotal()).isEqualByComparingTo("3850.00");
        assertThat(result.getTotalCost()).isEqualByComparingTo("2240.00");

        BigDecimal allocatedSum = result.getLines().stream()
                .map(PricingService.PricedLine::getAllocatedBillDiscount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(allocatedSum).isEqualByComparingTo("110.00");
    }

    @Test
    void takeawayOrder_hasZeroServiceCharge() {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .orderType(OrderType.TAKEAWAY)
                .items(List.of(OrderItemRequest.builder().menuItemId(1L).quantity(1).build()))
                .applyServiceCharge(true)
                .build();

        PricingService.PricingResult result = pricingService.calculate(request, menuItems, settings, Role.CASHIER);

        assertThat(result.getServiceChargePercent()).isEqualByComparingTo("0.00");
        assertThat(result.getServiceChargeAmount()).isEqualByComparingTo("0.00");
        assertThat(result.getGrandTotal()).isEqualByComparingTo("1200.00");
    }

    @Test
    void cashierExceedingMaxDiscount_throwsDiscountLimitExceeded() {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .orderType(OrderType.TAKEAWAY)
                .items(List.of(OrderItemRequest.builder().menuItemId(1L).quantity(1).build()))
                .billDiscountType(DiscountType.PERCENTAGE)
                .billDiscountValue(new BigDecimal("25"))
                .build();

        assertThatThrownBy(() -> pricingService.calculate(request, menuItems, settings, Role.CASHIER))
                .isInstanceOf(DiscountLimitExceededException.class);
    }

    @Test
    void adminExceedingCashierDiscountLimit_isAllowed() {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .orderType(OrderType.TAKEAWAY)
                .items(List.of(OrderItemRequest.builder().menuItemId(1L).quantity(1).build()))
                .billDiscountType(DiscountType.PERCENTAGE)
                .billDiscountValue(new BigDecimal("30"))
                .build();

        PricingService.PricingResult result = pricingService.calculate(request, menuItems, settings, Role.ADMIN);

        assertThat(result.getBillDiscountAmount()).isEqualByComparingTo("360.00");
        assertThat(result.getGrandTotal()).isEqualByComparingTo("840.00");
    }

    @Test
    void adminCanWaiveDineInServiceCharge_cashierCannot() {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .orderType(OrderType.DINE_IN)
                .items(List.of(OrderItemRequest.builder().menuItemId(1L).quantity(1).build()))
                .applyServiceCharge(false)
                .build();

        PricingService.PricingResult adminResult = pricingService.calculate(request, menuItems, settings, Role.ADMIN);
        assertThat(adminResult.getServiceChargeAmount()).isEqualByComparingTo("0.00");
        assertThat(adminResult.getGrandTotal()).isEqualByComparingTo("1200.00");

        assertThatThrownBy(() -> pricingService.calculate(request, menuItems, settings, Role.CASHIER))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void fixedDiscountGreaterThanLineTotal_capsAtLineTotalAndNeverGoesNegative() {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .orderType(OrderType.TAKEAWAY)
                .items(List.of(OrderItemRequest.builder()
                        .menuItemId(3L)
                        .quantity(1)
                        .discountType(DiscountType.FIXED)
                        .discountValue(new BigDecimal("500"))
                        .build()))
                .build();

        PricingService.PricingResult result = pricingService.calculate(request, menuItems, settings, Role.ADMIN);

        assertThat(result.getItemDiscountTotal()).isEqualByComparingTo("250.00");
        assertThat(result.getSubTotal()).isEqualByComparingTo("0.00");
        assertThat(result.getGrandTotal()).isEqualByComparingTo("0.00");
    }

    @Test
    void portionAndModifiers_calculateEffectiveUnitPriceCostAndMultiplier() {
        MenuItemPortion large = MenuItemPortion.builder()
                .menuItem(chickenKottu)
                .name("Large")
                .sellingPrice(new BigDecimal("1650.00"))
                .costPrice(new BigDecimal("980.00"))
                .recipeMultiplier(new BigDecimal("1.500"))
                .displayOrder(2)
                .active(true)
                .build();
        large.setId(10L);

        MenuItemModifier extraCheese = MenuItemModifier.builder()
                .menuItem(chickenKottu)
                .name("Extra Cheese")
                .price(new BigDecimal("250.00"))
                .cost(new BigDecimal("140.00"))
                .active(true)
                .build();
        extraCheese.setId(20L);

        MenuItemModifier extraEgg = MenuItemModifier.builder()
                .menuItem(chickenKottu)
                .name("Extra Egg")
                .price(new BigDecimal("120.00"))
                .cost(new BigDecimal("50.00"))
                .active(true)
                .build();
        extraEgg.setId(21L);

        chickenKottu.getPortions().add(large);
        chickenKottu.getModifiers().addAll(List.of(extraCheese, extraEgg));

        OrderCreateRequest request = OrderCreateRequest.builder()
                .orderType(OrderType.TAKEAWAY)
                .items(List.of(OrderItemRequest.builder()
                        .menuItemId(1L)
                        .portionId(10L)
                        .modifierIds(List.of(20L, 21L))
                        .kitchenNote("Less spicy")
                        .quantity(2)
                        .build()))
                .build();

        PricingService.PricingResult result = pricingService.calculate(request, menuItems, settings, Role.CASHIER);

        // Effective unit price = 1650 + 250 + 120 = 2020.00; qty 2 = 4040.00
        // Effective unit cost = 980 + 140 + 50 = 1170.00; qty 2 = 2340.00
        assertThat(result.getGrandTotal()).isEqualByComparingTo("4040.00");
        assertThat(result.getTotalCost()).isEqualByComparingTo("2340.00");

        PricingService.PricedLine line = result.getLines().get(0);
        assertThat(line.getPortionName()).isEqualTo("Large");
        assertThat(line.getModifiersSummary()).isEqualTo("Extra Cheese, Extra Egg");
        assertThat(line.getModifiersPrice()).isEqualByComparingTo("370.00");
        assertThat(line.getModifiersCost()).isEqualByComparingTo("190.00");
        assertThat(line.getKitchenNote()).isEqualTo("Less spicy");
        assertThat(line.getRecipeMultiplier()).isEqualByComparingTo("1.500");
        assertThat(line.getUnitPrice()).isEqualByComparingTo("2020.00");
        assertThat(line.getUnitCost()).isEqualByComparingTo("1170.00");
    }
}
