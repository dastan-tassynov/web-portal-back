package com.centernit.webportal.dto;

import lombok.Data;

@Data
public class CreateLessonTranslationDTO {
    private String language;

    private String title;

    private String textMaterial;
}
