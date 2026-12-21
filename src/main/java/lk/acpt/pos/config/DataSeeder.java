package lk.acpt.pos.config;

import lk.acpt.pos.entity.Category;
import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.MenuItemModifier;
import lk.acpt.pos.entity.MenuItemPortion;
import lk.acpt.pos.entity.RecipeItem;
import lk.acpt.pos.entity.RestaurantTable;
import lk.acpt.pos.entity.Settings;
import lk.acpt.pos.entity.StockMovement;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.Role;
import lk.acpt.pos.enums.StockMovementType;
import lk.acpt.pos.enums.Unit;
import lk.acpt.pos.repository.CategoryRepository;
import lk.acpt.pos.repository.IngredientRepository;
import lk.acpt.pos.repository.MenuItemRepository;
import lk.acpt.pos.repository.RestaurantTableRepository;
import lk.acpt.pos.repository.SettingsRepository;
import lk.acpt.pos.repository.StockMovementRepository;
import lk.acpt.pos.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SettingsRepository settingsRepository;
    private final CategoryRepository categoryRepository;
    private final IngredientRepository ingredientRepository;
    private final StockMovementRepository stockMovementRepository;
    private final MenuItemRepository menuItemRepository;
    private final RestaurantTableRepository restaurantTableRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;
    private final Environment environment;

    @Override
    @Transactional
    public void run(String... args) {
        User admin = seedUsers();
        seedSettings();

        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!isProd) {
            seedSampleMenuData(admin);
            seedSamplePortionsAndModifiers();
            seedSampleTables();
        }
    }

    private User seedUsers() {
        User admin = userRepository.findByUsername("admin").orElseGet(() -> {
            User created = User.builder()
                    .fullName("System Admin")
                    .username("admin")
                    .passwordHash(passwordEncoder.encode(adminProperties.getDefaultPassword()))
                    .role(Role.ADMIN)
                    .active(true)
                    .build();
            log.info("Seeded default admin user");
            return userRepository.save(created);
        });

        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!isProd && !userRepository.existsByUsername("cashier")) {
            User cashier = User.builder()
                    .fullName("Nimal Perera")
                    .username("cashier")
                    .passwordHash(passwordEncoder.encode("cashier123"))
                    .role(Role.CASHIER)
                    .active(true)
                    .build();
            userRepository.save(cashier);
            log.info("Seeded default dev cashier user");
        }

        return admin;
    }

    private void seedSettings() {
        if (!settingsRepository.existsById(Settings.DEFAULT_ID)) {
            Settings settings = Settings.builder()
                    .id(Settings.DEFAULT_ID)
                    .shopName("Ceylon Spice Kitchen")
                    .shopAddress("123 Galle Road, Colombo 03")
                    .shopPhone("011 234 5678")
                    .receiptFooter("Thank you! Come again.")
                    .serviceChargePercent(new BigDecimal("10.00"))
                    .maxCashierDiscountPercent(new BigDecimal("20.00"))
                    .build();
            settingsRepository.save(settings);
            log.info("Seeded default shop settings");
        }
    }

    private void seedSampleMenuData(User admin) {
        if (categoryRepository.count() > 0 || ingredientRepository.count() > 0 || menuItemRepository.count() > 0) {
            return;
        }

        Category kottu = saveCategory("Kottu", 1);
        Category friedRice = saveCategory("Fried Rice", 2);
        saveCategory("Rice & Curry", 3);
        Category devilled = saveCategory("Devilled", 4);
        Category beverages = saveCategory("Beverages", 5);
        saveCategory("Desserts", 6);

        Ingredient roti = saveIngredient("Godamba Roti", Unit.PCS, "100.000", "20.000", "60.00", admin);
        Ingredient chicken = saveIngredient("Chicken", Unit.KG, "15.000", "3.000", "1600.00", admin);
        Ingredient egg = saveIngredient("Egg", Unit.PCS, "120.000", "24.000", "45.00", admin);
        Ingredient cheese = saveIngredient("Cheese", Unit.KG, "4.000", "1.000", "3200.00", admin);
        Ingredient leeks = saveIngredient("Leeks", Unit.KG, "5.000", "1.000", "450.00", admin);
        Ingredient carrot = saveIngredient("Carrot", Unit.KG, "5.000", "1.000", "400.00", admin);
        Ingredient oil = saveIngredient("Cooking Oil", Unit.L, "10.000", "2.000", "950.00", admin);
        Ingredient rice = saveIngredient("Basmati Rice", Unit.KG, "25.000", "5.000", "520.00", admin);
        Ingredient chiliPaste = saveIngredient("Chili Paste", Unit.KG, "2.500", "0.500", "1800.00", admin);
        Ingredient coke = saveIngredient("Coca-Cola 400ml", Unit.PCS, "48.000", "12.000", "170.00", admin);
        Ingredient water = saveIngredient("Water Bottle 500ml", Unit.PCS, "60.000", "15.000", "80.00", admin);

        saveMenuItem("KOT-CHK", "Chicken Kottu", kottu, "1200.00", "700.00", Map.of(
                roti, "2.000", chicken, "0.150", egg, "1.000", leeks, "0.030", carrot, "0.030", oil, "0.020"
        ));
        saveMenuItem("KOT-EGG", "Egg Kottu", kottu, "900.00", "480.00", Map.of(
                roti, "2.000", egg, "2.000", leeks, "0.030", carrot, "0.030", oil, "0.020"
        ));
        saveMenuItem("KOT-CHS", "Cheese Kottu", kottu, "1500.00", "900.00", Map.of(
                roti, "2.000", chicken, "0.150", cheese, "0.080", egg, "1.000", leeks, "0.030", oil, "0.020"
        ));
        saveMenuItem("KOT-VEG", "Vegetable Kottu", kottu, "750.00", "380.00", Map.of(
                roti, "2.000", leeks, "0.050", carrot, "0.050", oil, "0.020"
        ));
        saveMenuItem("FR-CHK", "Chicken Fried Rice", friedRice, "1100.00", "620.00", Map.of(
                rice, "0.200", chicken, "0.150", egg, "1.000", leeks, "0.030", carrot, "0.030", oil, "0.020"
        ));
        saveMenuItem("FR-EGG", "Egg Fried Rice", friedRice, "950.00", "500.00", Map.of(
                rice, "0.200", egg, "2.000", leeks, "0.030", carrot, "0.030", oil, "0.020"
        ));
        saveMenuItem("FR-NAS", "Nasi Goreng", friedRice, "1400.00", "820.00", Map.of(
                rice, "0.200", chicken, "0.150", egg, "1.000", chiliPaste, "0.025", oil, "0.025"
        ));
        saveMenuItem("DEV-CHK", "Devilled Chicken", devilled, "1300.00", "750.00", Map.of(
                chicken, "0.250", chiliPaste, "0.030", oil, "0.030"
        ));
        saveMenuItem("BEV-COK", "Coca-Cola 400ml", beverages, "250.00", "170.00", Map.of(
                coke, "1.000"
        ));
        saveMenuItem("BEV-WAT", "Water Bottle 500ml", beverages, "150.00", "80.00", Map.of(
                water, "1.000"
        ));

        log.info("Seeded sample dev categories, ingredients, and menu items");
    }

    private Category saveCategory(String name, int displayOrder) {
        return categoryRepository.save(Category.builder()
                .name(name)
                .displayOrder(displayOrder)
                .active(true)
                .build());
    }

    private Ingredient saveIngredient(
            String name,
            Unit unit,
            String stock,
            String reorderLevel,
            String unitCost,
            User admin
    ) {
        BigDecimal openingStock = new BigDecimal(stock);
        Ingredient ingredient = ingredientRepository.save(Ingredient.builder()
                .name(name)
                .unit(unit)
                .currentStock(openingStock)
                .reorderLevel(new BigDecimal(reorderLevel))
                .unitCost(new BigDecimal(unitCost))
                .active(true)
                .build());
        stockMovementRepository.save(StockMovement.builder()
                .ingredient(ingredient)
                .type(StockMovementType.PURCHASE)
                .quantityChange(openingStock)
                .balanceAfter(openingStock)
                .note("Opening stock")
                .user(admin)
                .build());
        return ingredient;
    }

    private void saveMenuItem(
            String code,
            String name,
            Category category,
            String sellingPrice,
            String costPrice,
            Map<Ingredient, String> recipe
    ) {
        MenuItem item = MenuItem.builder()
                .code(code)
                .name(name)
                .category(category)
                .sellingPrice(new BigDecimal(sellingPrice))
                .costPrice(new BigDecimal(costPrice))
                .active(true)
                .build();
        for (Map.Entry<Ingredient, String> entry : recipe.entrySet()) {
            item.getRecipeItems().add(RecipeItem.builder()
                    .menuItem(item)
                    .ingredient(entry.getKey())
                    .quantity(new BigDecimal(entry.getValue()))
                    .build());
        }
        menuItemRepository.save(item);
    }

    private void seedSamplePortionsAndModifiers() {
        menuItemRepository.findByCodeIgnoreCase("KOT-CHK").ifPresent(item -> {
            boolean changed = false;
            if (item.getPortions().isEmpty()) {
                item.getPortions().add(MenuItemPortion.builder()
                        .menuItem(item).name("Regular")
                        .sellingPrice(new BigDecimal("1200.00")).costPrice(new BigDecimal("700.00"))
                        .recipeMultiplier(new BigDecimal("1.000")).displayOrder(1).active(true).build());
                item.getPortions().add(MenuItemPortion.builder()
                        .menuItem(item).name("Large")
                        .sellingPrice(new BigDecimal("1650.00")).costPrice(new BigDecimal("980.00"))
                        .recipeMultiplier(new BigDecimal("1.500")).displayOrder(2).active(true).build());
                changed = true;
            }
            if (item.getModifiers().isEmpty()) {
                item.getModifiers().add(MenuItemModifier.builder()
                        .menuItem(item).name("Extra Cheese")
                        .price(new BigDecimal("250.00")).cost(new BigDecimal("140.00")).active(true).build());
                item.getModifiers().add(MenuItemModifier.builder()
                        .menuItem(item).name("Extra Egg")
                        .price(new BigDecimal("120.00")).cost(new BigDecimal("50.00")).active(true).build());
                changed = true;
            }
            if (changed) {
                menuItemRepository.save(item);
            }
        });

        menuItemRepository.findByCodeIgnoreCase("FR-EGG").ifPresent(item -> {
            boolean changed = false;
            if (item.getPortions().isEmpty()) {
                item.getPortions().add(MenuItemPortion.builder()
                        .menuItem(item).name("Regular")
                        .sellingPrice(new BigDecimal("950.00")).costPrice(new BigDecimal("500.00"))
                        .recipeMultiplier(new BigDecimal("1.000")).displayOrder(1).active(true).build());
                item.getPortions().add(MenuItemPortion.builder()
                        .menuItem(item).name("Large")
                        .sellingPrice(new BigDecimal("1350.00")).costPrice(new BigDecimal("720.00"))
                        .recipeMultiplier(new BigDecimal("1.500")).displayOrder(2).active(true).build());
                changed = true;
            }
            if (item.getModifiers().isEmpty()) {
                item.getModifiers().add(MenuItemModifier.builder()
                        .menuItem(item).name("Extra Cheese")
                        .price(new BigDecimal("250.00")).cost(new BigDecimal("140.00")).active(true).build());
                item.getModifiers().add(MenuItemModifier.builder()
                        .menuItem(item).name("Extra Egg")
                        .price(new BigDecimal("120.00")).cost(new BigDecimal("50.00")).active(true).build());
                changed = true;
            }
            if (changed) {
                menuItemRepository.save(item);
            }
        });
    }

    private void seedSampleTables() {
        if (restaurantTableRepository.count() > 0) {
            return;
        }
        saveTable("T1", 4, "Indoor", 1);
        saveTable("T2", 4, "Indoor", 2);
        saveTable("T3", 4, "Indoor", 3);
        saveTable("T4", 6, "Indoor", 4);
        saveTable("Garden 1", 6, "Garden", 5);
        saveTable("VIP 1", 8, "VIP", 6);
        log.info("Seeded sample dev restaurant tables");
    }

    private void saveTable(String name, int capacity, String area, int displayOrder) {
        restaurantTableRepository.save(RestaurantTable.builder()
                .name(name)
                .capacity(capacity)
                .area(area)
                .displayOrder(displayOrder)
                .active(true)
                .build());
    }
}
