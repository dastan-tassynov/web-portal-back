package com.centernit.webportal.dto.quiz;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.Map;

@Data
public class QuizSubmitRequest {
    @NotNull(message = "Не указана попытка теста")
    private Long attemptId;

    /** questionId -> answerId. Неотвеченные вопросы засчитываются как неверные. */
    @NotNull(message = "Ответы отсутствуют")
    private Map<Long, Long> answers = new HashMap<>();
}
