package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SupplierResponseDTO {

    private Long id;
    private String name;
    private String contactName;
    private String email;
    private String phone;
    private String country;
    private Boolean active;
    private LocalDateTime createdAt;
    private Long companyId;
}
