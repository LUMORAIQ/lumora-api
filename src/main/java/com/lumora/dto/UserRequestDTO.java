package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRequestDTO {

    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private Boolean active;
    private Long companyId;
    private Long departmentId;
    private Long roleId;
}