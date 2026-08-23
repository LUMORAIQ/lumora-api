package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleRequestDTO {

    private String name;
    private String description;
    private String permissions;
    private Boolean active;
}
