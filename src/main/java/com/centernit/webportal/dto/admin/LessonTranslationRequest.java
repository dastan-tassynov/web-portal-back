package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class LessonTranslationRequest {
    @NotBlank(message = "Укажите язык перевода")
    private String language;

    @NotBlank(message = "Укажите название урока")
    @Size(max = 255)
    private String title;

    private String textMaterial;
}
