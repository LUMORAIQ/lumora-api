package com.lumora.dto;

import com.lumora.entity.SaleType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SaleInput(
        @NotNull @PastOrPresent LocalDateTime saleDate,
        @NotNull SaleType saleType,
        @NotBlank @Size(max = 50) String paymentMethod,
        @NotNull @Positive Long storeId,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Line> items) {
    public record Line(
            @NotNull @Positive Long productId,
            @NotNull @Positive @Max(100000) Integer quantity,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal unitPrice,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal discount,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal tax) {}
}
