package com.lumora.dto;

import com.lumora.entity.SaleType;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class SaleRequestDTO {

    @NotNull private LocalDateTime saleDate;
    @NotNull private SaleType saleType;

    @NotBlank
    @Size(max = 50)
    private String paymentMethod;

    @NotNull @PositiveOrZero private BigDecimal subtotal;
    @NotNull @PositiveOrZero private BigDecimal tax;
    @NotNull @PositiveOrZero private BigDecimal total;
    @NotNull @Positive private Long storeId;
}
