package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StoreRequestDTO {

    private String name;
    private String city;
    private String country;
    private String address;
    private Boolean active;
    private Long companyId;
}
