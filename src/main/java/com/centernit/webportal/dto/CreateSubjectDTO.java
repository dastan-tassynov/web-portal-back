package com.centernit.webportal.dto;

import lombok.Data;

@Data
public class CreateSubjectDTO {
    private String programCode;

    private String language;

    private String title;

    private String description;

    private Integer hours;
}
