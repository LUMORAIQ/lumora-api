package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CompanyRequestDTO {

    private String name;
    private String legalName;
    private String taxId;
    private String industry;
    private String country;
}