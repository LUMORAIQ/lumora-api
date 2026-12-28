package com.lumora.service;

import com.lumora.entity.*;
import com.lumora.repository.*;
import com.lumora.security.TenantContext;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {
    private final SaleRepository sales;
    private final StoreRepository stores;
    private final InventoryRepository inventory;
    private final KpiTargetRepository targets;
    private final TenantContext tenant;

    public record Point(LocalDate date, BigDecimal revenue, long transactions) {}

    public record StoreMetric(Long id, String name, BigDecimal revenue, long transactions) {}

    public record StockAlert(
            Long id,
            String store,
            String product,
            Integer quantity,
            Integer minimum,
            Integer maximum,
            String status) {}

    public record Metrics(
            BigDecimal revenue,
            BigDecimal previousRevenue,
            Long transactions,
            Long previousTransactions,
            BigDecimal averageTicket,
            BigDecimal previousAverageTicket,
            Long activeStores,
            Long lowStock,
            Long excessStock) {}

    public record Snapshot(
            LocalDate from,
            LocalDate to,
            Metrics metrics,
            List<Point> daily,
            List<StoreMetric> stores,
            List<StockAlert> alerts,
            BigDecimal monthlyGoal,
            BigDecimal monthRevenue,
            String targetPeriod,
            List<String> recommendations) {}

    public Snapshot snapshot(LocalDate from, LocalDate to, Long storeId) {
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days < 1 || days > 366)
            throw TenantErrors.invalid("Date range must be between 1 and 366 days");
        Long company = tenant.companyId();
        if (storeId != null && stores.findByIdAndCompany_Id(storeId, company).isEmpty())
            throw TenantErrors.missing();
        List<Sale> current = period(company, from, to, storeId);
        List<Sale> previous = period(company, from.minusDays(days), from.minusDays(1), storeId);
        List<Store> branches =
                stores.findAllByCompany_Id(company).stream()
                        .filter(s -> storeId == null || s.getId().equals(storeId))
                        .toList();
        List<Inventory> stock =
                inventory.findAllByStore_Company_Id(company).stream()
                        .filter(i -> storeId == null || i.getStore().getId().equals(storeId))
                        .toList();
        long low = stock.stream().filter(i -> i.getQuantity() < i.getMinimumStock()).count(),
                excess = stock.stream().filter(i -> i.getQuantity() > i.getMaximumStock()).count();
        BigDecimal revenue = sum(current), old = sum(previous);
        Map<LocalDate, List<Sale>> byDay =
                current.stream().collect(Collectors.groupingBy(s -> s.getSaleDate().toLocalDate()));
        List<Point> daily =
                from.datesUntil(to.plusDays(1))
                        .map(
                                d -> {
                                    var rows = byDay.getOrDefault(d, List.of());
                                    return new Point(d, sum(rows), rows.size());
                                })
                        .toList();
        Map<Long, List<Sale>> byStore =
                current.stream().collect(Collectors.groupingBy(s -> s.getStore().getId()));
        List<StoreMetric> ranking =
                branches.stream()
                        .map(
                                b -> {
                                    var rows = byStore.getOrDefault(b.getId(), List.of());
                                    return new StoreMetric(
                                            b.getId(), b.getName(), sum(rows), rows.size());
                                })
                        .sorted(Comparator.comparing(StoreMetric::revenue).reversed())
                        .toList();
        List<StockAlert> alerts =
                stock.stream()
                        .filter(
                                i ->
                                        i.getQuantity() < i.getMinimumStock()
                                                || i.getQuantity() > i.getMaximumStock())
                        .sorted(
                                Comparator.comparing(
                                                (Inventory i) ->
                                                        i.getQuantity() >= i.getMinimumStock())
                                        .thenComparing(Inventory::getId))
                        .map(
                                i ->
                                        new StockAlert(
                                                i.getId(),
                                                i.getStore().getName(),
                                                i.getProduct().getName(),
                                                i.getQuantity(),
                                                i.getMinimumStock(),
                                                i.getMaximumStock(),
                                                i.getQuantity() < i.getMinimumStock()
                                                        ? "LOW"
                                                        : "EXCESS"))
                        .toList();
        YearMonth month = YearMonth.from(to);
        BigDecimal goal =
                storeId == null
                        ? targets.findByCompany_IdAndPeriod(company, month.toString())
                                .map(KpiTarget::getRevenueGoal)
                                .orElse(null)
                        : null;
        BigDecimal monthRevenue = sum(period(company, month.atDay(1), to, storeId));
        List<String> rec = new ArrayList<>();
        if (low > 0)
            rec.add(
                    low
                            + " referencias por debajo del mínimo. Prioriza reposición y revisa"
                            + " plazos de proveedores.");
        if (excess > 0)
            rec.add(
                    excess
                            + " referencias por encima del máximo. Revisa rotación y próximas"
                            + " compras.");
        if (!previous.isEmpty() && revenue.compareTo(old) < 0)
            rec.add(
                    "La facturación cayó frente al periodo anterior equivalente. Revisa las ventas"
                        + " por tienda.");
        if (goal != null && monthRevenue.compareTo(goal) < 0)
            rec.add(
                    "Objetivo mensual pendiente: faltan "
                            + java.text.NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES")).format(goal.subtract(monthRevenue))
                            + " para alcanzar la meta.");
        if (current.isEmpty())
            rec.add("No hay ventas en el periodo elegido. Comprueba los filtros o importa datos.");
        if (rec.isEmpty())
            rec.add(
                    "No se detectan desviaciones según las reglas disponibles. Sigue"
                        + " monitorizando.");
        return new Snapshot(
                from,
                to,
                new Metrics(
                        revenue,
                        old,
                        (long) current.size(),
                        (long) previous.size(),
                        average(revenue, current.size()),
                        average(old, previous.size()),
                        branches.stream().filter(b -> Boolean.TRUE.equals(b.getActive())).count(),
                        low,
                        excess),
                daily,
                ranking,
                alerts,
                goal,
                monthRevenue,
                month.toString(),
                rec);
    }

    private List<Sale> period(Long company, LocalDate from, LocalDate to, Long store) {
        return sales
                .findAllByStore_Company_IdAndSaleDateGreaterThanEqualAndSaleDateLessThan(
                        company, from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                .stream()
                .filter(s -> store == null || store.equals(s.getStore().getId()))
                .toList();
    }

    private BigDecimal sum(List<Sale> rows) {
        return rows.stream().map(Sale::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal average(BigDecimal value, int count) {
        return count == 0
                ? BigDecimal.ZERO
                : value.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}
