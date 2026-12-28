package com.lumora.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRequestDTO {

    @NotBlank
    @Size(max = 100)
    private String firstName;

    @NotBlank
    @Size(max = 100)
    private String lastName;

    @NotBlank
    @Size(max = 150)
    @Email
    private String email;

    private String password;
    @NotNull private Boolean active;
    @NotNull @Positive private Long companyId;
    @NotNull @Positive private Long departmentId;
    @NotNull @Positive private Long roleId;
}
