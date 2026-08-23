package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SupplierRequestDTO {

    private String name;
    private String contactName;
    private String email;
    private String phone;
    private String country;
    private Boolean active;
    private Long companyId;
}

