package com.centernit.webportal.dto;

import lombok.Data;

@Data
public class CreateSubjectTranslationDTO {
    private String language;

    private String title;

    private String description;
}
