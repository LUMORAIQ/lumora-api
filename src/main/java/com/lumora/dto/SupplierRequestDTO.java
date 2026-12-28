package com.lumora.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SupplierRequestDTO {

    @NotBlank
    @Size(max = 150)
    private String name;

    @Size(max = 100)
    private String contactName;

    @Size(max = 150)
    @Email
    private String email;

    @Size(max = 20)
    private String phone;

    @Size(max = 100)
    private String country;

    @NotNull private Boolean active;
    @NotNull @Positive private Long companyId;
}
