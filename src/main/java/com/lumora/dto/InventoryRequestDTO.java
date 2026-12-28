package com.lumora.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryRequestDTO {

    @NotNull @PositiveOrZero private Integer quantity;
    @NotNull @PositiveOrZero private Integer minimumStock;
    @NotNull @PositiveOrZero private Integer maximumStock;

    @Size(max = 50)
    private String status;

    @NotNull @Positive private Long storeId;
    @NotNull @Positive private Long productId;
}
