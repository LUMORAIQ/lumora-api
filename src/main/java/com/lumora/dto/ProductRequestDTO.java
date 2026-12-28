package com.lumora.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ProductRequestDTO {

    @NotBlank
    @Size(max = 50)
    private String sku;

    @NotBlank
    @Size(max = 150)
    private String name;

    @Size(max = 500)
    private String description;

    @Size(max = 100)
    private String category;

    @NotNull @PositiveOrZero private BigDecimal unitPrice;

    @NotBlank
    @Size(max = 50)
    private String status;

    @NotNull @Positive private Long companyId;
    @NotNull @Positive private Long supplierId;
}
