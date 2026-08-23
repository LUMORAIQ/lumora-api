package com.lumora.dto;

import com.lumora.entity.SaleType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class SaleResponseDTO {

    private Long id;
    private LocalDateTime saleDate;
    private SaleType saleType;
    private String paymentMethod;
    private BigDecimal subtotal;
    private BigDecimal tax;
    private BigDecimal total;
    private LocalDateTime createdAt;
    private Long storeId;
}
