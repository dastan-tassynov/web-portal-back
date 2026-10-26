package com.centernit.webportal.dto;

import lombok.Data;

@Data
public class SubjectConstructorDTO {
    private Long id;

    private String programCode;

    private String language;

    private String title;

    private String description;

    private boolean hasRu;

    private boolean hasKz;
}
