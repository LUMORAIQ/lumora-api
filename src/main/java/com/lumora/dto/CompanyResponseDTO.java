package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class CompanyResponseDTO {

    private Long id;
    private String name;
    private String legalName;
    private String taxId;
    private String industry;
    private String country;
    private LocalDateTime createdAt;
}