package com.centernit.webportal.dto.quiz;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Вариант ответа для студента — без признака правильности. */
@Getter
@AllArgsConstructor
public class QuizAnswerDTO {
    private final Long id;
    private final String answerText;
}
