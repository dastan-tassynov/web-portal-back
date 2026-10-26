package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** Перевод курса: название + описание на другом языке. */
@Data
public class TranslationRequest {
    @NotBlank(message = "Укажите язык перевода")
    private String language;

    @NotBlank(message = "Укажите название")
    @Size(max = 255)
    private String title;

    @Size(max = 10000)
    private String description;

    /** Задачи курса на этом языке (по строке на задачу). */
    @Size(max = 20000)
    private String objectives;
}
