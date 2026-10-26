package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class DirectionRequest {
    @NotBlank(message = "Укажите название на русском")
    @Size(max = 200)
    private String titleRu;

    @NotBlank(message = "Укажите название на казахском")
    @Size(max = 200)
    private String titleKz;

    @Size(max = 16)
    private String icon;

    private int sortOrder;
}
