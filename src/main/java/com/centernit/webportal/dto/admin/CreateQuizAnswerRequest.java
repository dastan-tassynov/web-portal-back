package com.centernit.webportal.dto.admin;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class CreateQuizAnswerRequest {
    @NotBlank(message = "Текст ответа не может быть пустым")
    @Size(max = 1000)
    private String answerText;

    /**
     * Фронтенд отправляет поле «isCorrect». Раньше DTO ждал «correct», поэтому
     * все ответы, созданные через конструктор, сохранялись как неправильные.
     */
    @JsonAlias("isCorrect")
    private boolean correct;
}
