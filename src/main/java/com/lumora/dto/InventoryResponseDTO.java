package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class InventoryResponseDTO {

    private Long id;
    private Integer quantity;
    private Integer minimumStock;
    private Integer maximumStock;
    private String status;
    private LocalDateTime updatedAt;
    private Long storeId;
    private Long productId;
}
