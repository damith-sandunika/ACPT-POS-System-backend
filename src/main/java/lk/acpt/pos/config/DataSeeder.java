package lk.acpt.pos.config;

import lk.acpt.pos.entity.Settings;
import lk.acpt.pos.entity.User;
import lk.acpt.pos.enums.Role;
import lk.acpt.pos.repository.SettingsRepository;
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

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SettingsRepository settingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;
    private final Environment environment;

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedSettings();
    }

    private void seedUsers() {
        if (!userRepository.existsByUsername("admin")) {
            User admin = User.builder()
                    .fullName("System Admin")
                    .username("admin")
                    .passwordHash(passwordEncoder.encode(adminProperties.getDefaultPassword()))
                    .role(Role.ADMIN)
                    .active(true)
                    .build();
            userRepository.save(admin);
            log.info("Seeded default admin user");
        }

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
}
