package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/** Детали курса для каталога: направление, часы, задачи (на основном языке курса), разработчики. */
@Data
public class SubjectDetailsRequest {
    private Long directionId;

    /** Код образовательной программы Өрлеу (programmUniqueCode из /op) — без него студент не уйдёт в реестр. */
    @Size(max = 100)
    private String programCode;

    @Min(0)
    @Max(10000)
    private Integer hours;

    @Size(max = 20000)
    private String objectives;

    /** Посткурсовое сопровождение (п. 24.4): HTML из Word или текст. null — не менять. */
    @Size(max = 20_000_000)
    private String postCourseMaterials;

    @Valid
    @Size(max = 30)
    private List<Author> authors = new ArrayList<>();

    @Data
    public static class Author {
        @NotBlank(message = "Укажите ФИО разработчика")
        @Size(max = 200)
        private String fullName;

        @Size(max = 200)
        private String position;
    }
}
