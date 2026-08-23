package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryRequestDTO {

    private Integer quantity;
    private Integer minimumStock;
    private Integer maximumStock;
    private String status;
    private Long storeId;
    private Long productId;
}
