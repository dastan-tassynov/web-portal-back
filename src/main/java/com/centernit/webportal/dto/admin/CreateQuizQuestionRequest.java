package com.centernit.webportal.dto.admin;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

@Data
public class CreateQuizQuestionRequest {
    /** Если не указан — берётся основной язык курса. */
    private String language;

    @NotBlank(message = "Введите текст вопроса")
    @Size(max = 2000)
    private String questionText;

    @Valid
    @NotEmpty(message = "Добавьте варианты ответа")
    @Size(min = 2, max = 10, message = "Нужно от 2 до 10 вариантов ответа")
    private List<CreateQuizAnswerRequest> answers = new ArrayList<>();
}
