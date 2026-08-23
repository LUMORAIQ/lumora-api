package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class RoleResponseDTO {

    private Long id;
    private String name;
    private String description;
    private String permissions;
    private Boolean active;
    private LocalDateTime createdAt;
}
