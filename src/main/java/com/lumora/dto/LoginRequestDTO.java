package com.lumora.dto;

import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequestDTO {

    @NotBlank @Email private String email;

    @NotBlank
    @Size(max = 200)
    private String password;
}
