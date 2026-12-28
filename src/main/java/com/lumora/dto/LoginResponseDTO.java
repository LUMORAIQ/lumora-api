package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginResponseDTO {

    private String token;
    private String email;
    private String role;

    private Long companyId;
    private String firstName;
    private String lastName;

    public LoginResponseDTO(
            String token,
            String email,
            String role,
            Long companyId,
            String firstName,
            String lastName) {
        this.token = token;
        this.email = email;
        this.role = role;
        this.companyId = companyId;
        this.firstName = firstName;
        this.lastName = lastName;
    }
}
