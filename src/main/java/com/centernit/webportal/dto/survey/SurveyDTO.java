package com.centernit.webportal.dto.survey;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.Map;

/** Анкета слушателя на языке пользователя + уже сохранённые ответы. */
@Getter
@Builder
public class SurveyDTO {
    private final boolean completed;
    private final String agreementUrl;
    private final List<Question> questions;
    /** Ключ вопроса → ответ (ключ варианта или текст). Для новых — подстановка из профиля. */
    private final Map<String, String> answers;

    @Getter
    @AllArgsConstructor
    public static class Question {
        private final String key;
        private final String text;
        private final boolean choice;
        private final boolean allowOther;
        private final List<Option> options;
    }

    @Getter
    @AllArgsConstructor
    public static class Option {
        private final String key;
        private final String label;
    }
}
