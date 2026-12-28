package com.lumora.controller;

import com.lumora.entity.KpiTarget;
import com.lumora.repository.*;
import com.lumora.security.TenantContext;
import com.lumora.service.TenantErrors;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import lombok.RequiredArgsConstructor;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/kpis")
@RequiredArgsConstructor
public class KpiController {
    private final KpiTargetRepository targets;
    private final CompanyRepository companies;
    private final TenantContext tenant;

    public record Target(
            @NotBlank String period,
            @NotNull @Positive @Digits(integer = 16, fraction = 2) BigDecimal revenueGoal) {}

    @GetMapping
    public Target get(@RequestParam String period) {
        validate(period);
        return targets.findByCompany_IdAndPeriod(tenant.companyId(), period)
                .map(t -> new Target(t.getPeriod(), t.getRevenueGoal()))
                .orElseThrow(TenantErrors::missing);
    }

    @PutMapping
    @Transactional
    public Target save(@Valid @RequestBody Target input) {
        validate(input.period());
        Long company = tenant.companyId();
        KpiTarget t =
                targets.findByCompany_IdAndPeriod(company, input.period())
                        .orElseGet(KpiTarget::new);
        t.setCompany(companies.findById(company).orElseThrow(TenantErrors::missing));
        t.setPeriod(input.period());
        t.setRevenueGoal(input.revenueGoal());
        targets.save(t);
        return input;
    }

    private void validate(String period) {
        try {
            if (period.length() != 7) throw new IllegalArgumentException();
            YearMonth.parse(period);
        } catch (Exception e) {
            throw TenantErrors.invalid("Period must be YYYY-MM");
        }
    }
}
