package com.lumora.config;

import com.lumora.entity.*;
import com.lumora.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.*;
import java.time.*;
import java.util.*;

@Configuration
public class DataInitializer {
    @Bean
    @ConditionalOnProperty(name = "lumora.seed-demo", havingValue = "true")
    CommandLineRunner demoData(SeedService seed) {
        return args -> seed.demo();
    }

    @Bean
    @ConditionalOnProperty(name = "lumora.bootstrap", havingValue = "true")
    CommandLineRunner bootstrap(SeedService seed, org.springframework.core.env.Environment env) {
        return args ->
                seed.provision(
                        env.getRequiredProperty("LUMORA_COMPANY_NAME"),
                        env.getRequiredProperty("LUMORA_COMPANY_TAX_ID"),
                        env.getRequiredProperty("LUMORA_ADMIN_EMAIL"),
                        env.getRequiredProperty("LUMORA_ADMIN_PASSWORD"));
    }
}

@org.springframework.stereotype.Service
@RequiredArgsConstructor
class SeedService {
    private final CompanyRepository companies;
    private final RoleRepository roles;
    private final DepartmentRepository departments;
    private final UserRepository users;
    private final StoreRepository stores;
    private final SupplierRepository suppliers;
    private final ProductRepository products;
    private final InventoryRepository inventory;
    private final InventoryMovementRepository movements;
    private final SaleRepository sales;
    private final KpiTargetRepository targets;
    private final PasswordEncoder encoder;

    private Role role(String name) {
        return roles.findByName(name)
                .orElseGet(
                        () -> {
                            Role r = new Role();
                            r.setName(name);
                            r.setDescription(name);
                            r.setPermissions(name);
                            r.setActive(true);
                            r.setCreatedAt(LocalDateTime.now());
                            return roles.save(r);
                        });
    }

    private Company company(String name, String taxId) {
        Company c = new Company();
        c.setName(name);
        c.setLegalName(name + " S.L.");
        c.setTaxId(taxId);
        c.setIndustry("Retail");
        c.setCountry("España");
        c.setCreatedAt(LocalDateTime.now());
        return companies.save(c);
    }

    private Department department(Company company) {
        Department d = new Department();
        d.setCompany(company);
        d.setName("Dirección");
        d.setActive(true);
        d.setCreatedAt(LocalDateTime.now());
        return departments.save(d);
    }

    private void user(Company c, Department d, Role r, String email, String password, String name) {
        User u = new User();
        u.setFirstName(name);
        u.setLastName("Demo");
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setActive(true);
        u.setCompany(c);
        u.setRole(r);
        u.setDepartment(d);
        u.setCreatedAt(LocalDateTime.now());
        users.save(u);
    }

    @Transactional
    public void provision(String name, String tax, String email, String password) {
        if (password.length() < 12
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Bootstrap password must contain 12-72 UTF-8 bytes");
        email = email.strip().toLowerCase(Locale.ROOT);
        if (users.findByEmail(email).isPresent()) return;
        if (companies.findByTaxId(tax).isPresent())
            throw new IllegalArgumentException("Company already exists; use its administrator");
        Company c = company(name, tax);
        role("MANAGER");
        role("VIEWER");
        user(c, department(c), role("ADMIN"), email, password, "Administrator");
    }

    @Transactional
    public void demo() {
        role("ADMIN");
        role("MANAGER");
        role("VIEWER");
        if (companies.findByTaxId("DEMO-LUMORA").isPresent()) return;
        Company c = company("Costa Norte Retail", "DEMO-LUMORA");
        Department d = department(c);
        user(c, d, role("ADMIN"), "demo@lumora.local", "LumoraDemo2026!", "Alex");
        user(c, d, role("MANAGER"), "manager@lumora.local", "LumoraDemo2026!", "Dani");
        user(c, d, role("VIEWER"), "viewer@lumora.local", "LumoraDemo2026!", "Mar");
        Company other = company("Otra organización de prueba", "DEMO-OTHER");
        user(
                other,
                department(other),
                role("ADMIN"),
                "other@lumora.local",
                "LumoraDemo2026!",
                "Sam");
        String[] cities = {"Santander", "Torrelavega", "Bilbao", "Oviedo"};
        List<Store> branches = new ArrayList<>();
        for (String city : cities) {
            Store s = new Store();
            s.setName(city + " Centro");
            s.setCity(city);
            s.setCountry("España");
            s.setActive(true);
            s.setCompany(c);
            s.setCreatedAt(LocalDateTime.now());
            branches.add(stores.save(s));
        }
        Supplier sup = new Supplier();
        sup.setName("Distribuciones Cantábricas");
        sup.setCountry("España");
        sup.setActive(true);
        sup.setCreatedAt(LocalDateTime.now());
        sup.setCompany(c);
        sup = suppliers.save(sup);
        String[] names = {
            "Café de origen",
            "Aceite de oliva virgen",
            "Pan artesanal",
            "Granola premium",
            "Leche de avena",
            "Chocolate negro",
            "Arroz integral",
            "Miel de montaña",
            "Frutos secos",
            "Té verde",
            "Pasta fresca",
            "Conservas del norte"
        };
        List<Product> catalog = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            Product product = new Product();
            product.setName(names[i]);
            product.setCategory(
                    new String[] {
                                "Bebidas",
                                "Despensa",
                                "Panadería",
                                "Desayuno",
                                "Bebidas",
                                "Dulces",
                                "Despensa",
                                "Desayuno",
                                "Desayuno",
                                "Bebidas",
                                "Despensa",
                                "Despensa"
                            }
                            [i]);
            product.setSku("CN-" + (100 + i));
            product.setUnitPrice(BigDecimal.valueOf(3.50 + i * 1.25));
            product.setStatus("ACTIVE");
            product.setCompany(c);
            product.setSupplier(sup);
            product.setCreatedAt(LocalDateTime.now());
            catalog.add(products.save(product));
        }
        Random random = new Random(42);
        for (Store s : branches)
            for (Product product : catalog) {
                Inventory i = new Inventory();
                int quantity = 8 + random.nextInt(145);
                i.setStore(s);
                i.setProduct(product);
                i.setQuantity(quantity);
                i.setMinimumStock(25);
                i.setMaximumStock(120);
                i.setStatus(quantity < 25 ? "LOW" : quantity > 120 ? "EXCESS" : "OK");
                i.setUpdatedAt(LocalDateTime.now());
                inventory.save(i);
                movements.save(
                        InventoryMovement.record(
                                i,
                                0,
                                quantity,
                                "OPENING",
                                "Saldo inicial (demostración)",
                                "Sistema"));
            }
        LocalDate today = LocalDate.now();
        for (int day = 59; day >= 0; day--)
            for (int branch = 0; branch < branches.size(); branch++) {
                int count = 3 + random.nextInt(5) + (day < 30 ? 2 : 0) + (branches.size() - branch);
                for (int j = 0; j < count; j++) {
                    Sale s = new Sale();
                    s.setStore(branches.get(branch));
                    LocalDateTime date = today.minusDays(day).atTime(9 + j % 8, random.nextInt(60));
                    s.setSaleDate(
                            date.isAfter(LocalDateTime.now())
                                    ? LocalDateTime.now().minusMinutes(1)
                                    : date);
                    s.setSaleType(j % 4 == 0 ? SaleType.ECOMMERCE : SaleType.POS);
                    s.setPaymentMethod(j % 4 == 0 ? "CARD" : "CASH");
                    s.setCreatedAt(LocalDateTime.now());
                    BigDecimal net = BigDecimal.ZERO, tax = BigDecimal.ZERO;
                    for (int line = 0; line < 2; line++) {
                        Product product = catalog.get(random.nextInt(catalog.size()));
                        int quantity = 1 + random.nextInt(6);
                        BigDecimal price = product.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
                        BigDecimal ln = price.multiply(BigDecimal.valueOf(quantity));
                        BigDecimal vat =
                                ln.multiply(new BigDecimal("0.10"))
                                        .setScale(2, RoundingMode.HALF_UP);
                        SaleItem item = new SaleItem();
                        item.setSale(s);
                        item.setProduct(product);
                        item.setQuantity(quantity);
                        item.setUnitPrice(price);
                        item.setDiscount(BigDecimal.ZERO);
                        item.setTax(vat);
                        item.setTotal(ln.add(vat));
                        s.getItems().add(item);
                        net = net.add(ln);
                        tax = tax.add(vat);
                    }
                    s.setSubtotal(net);
                    s.setTax(tax);
                    s.setTotal(net.add(tax));
                    sales.save(s);
                }
            }
        KpiTarget target = new KpiTarget();
        target.setCompany(c);
        target.setPeriod(YearMonth.now().toString());
        target.setRevenueGoal(new BigDecimal("85000.00"));
        targets.save(target);
    }
}
