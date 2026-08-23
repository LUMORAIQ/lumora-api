package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DepartmentRequestDTO {

    private String name;
    private String description;
    private String costCenter;
    private Boolean active;
}