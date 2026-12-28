package com.lumora.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class SaleItemRequestDTO {

    @NotNull @Positive private Integer quantity;
    @NotNull @PositiveOrZero private BigDecimal unitPrice;
    @NotNull @PositiveOrZero private BigDecimal discount;
    @NotNull @PositiveOrZero private BigDecimal tax;
    @NotNull @PositiveOrZero private BigDecimal total;
    @NotNull @Positive private Long saleId;
    @NotNull @Positive private Long productId;
}
