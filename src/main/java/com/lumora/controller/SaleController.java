package com.lumora.controller;

import com.lumora.dto.SaleInput;
import com.lumora.service.SaleOperations;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {
    private final SaleOperations sales;

    public record ImportRequest(@NotEmpty @Size(max = 500) List<@NotNull @Valid SaleInput> sales) {}

    @GetMapping
    public List<SaleOperations.View> findAll() {
        return sales.list();
    }

    @GetMapping("/{id}")
    public SaleOperations.View findById(@PathVariable Long id) {
        return sales.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SaleOperations.View create(@Valid @RequestBody SaleInput input) {
        return sales.create(input);
    }

    @PutMapping("/{id}")
    public SaleOperations.View update(@PathVariable Long id, @Valid @RequestBody SaleInput input) {
        return sales.update(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        sales.delete(id);
    }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    public List<SaleOperations.View> importSales(@Valid @RequestBody ImportRequest request) {
        return sales.importSales(request.sales());
    }
}
