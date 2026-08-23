package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ProductRequestDTO {

    private String sku;
    private String name;
    private String description;
    private BigDecimal unitPrice;
    private String status;
    private Long companyId;
    private Long supplierId;
}
