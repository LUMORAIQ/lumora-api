package com.lumora.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class StoreResponseDTO {

    private Long id;
    private String name;
    private String city;
    private String country;
    private String address;
    private Boolean active;
    private LocalDateTime createdAt;
    private Long companyId;
}
