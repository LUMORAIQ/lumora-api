package com.lumora.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CompanyRequestDTO {

    @NotBlank
    @Size(max = 100)
    private String name;

    @NotBlank
    @Size(max = 150)
    private String legalName;

    @NotBlank
    @Size(max = 30)
    private String taxId;

    @Size(max = 100)
    private String industry;

    @Size(max = 100)
    private String country;
}
