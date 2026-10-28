package com.centernit.webportal.dto.student;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

/** Данные для «Главной» личного кабинета. */
@Getter
@Builder
public class DashboardSummaryDTO {
    private final LocalDate today;
    private final int streakDays;
    private final int completedCount;
    private final int inProgressCount;
    private final List<WeekDay> week;
    private final List<MyCourse> courses;
    private final int profileCompleteness;
    private final boolean regionMissing;
    /** Анкета слушателя пройдена (нужна перед началом обучения). */
    private final boolean surveyCompleted;

    @Getter
    @AllArgsConstructor
    public static class WeekDay {
        private final LocalDate date;
        private final boolean active;
    }

    @Getter
    @Builder
    public static class MyCourse {
        private final Long id;
        private final String title;
        private final int progressPercent;
        @JsonProperty("isCompleted")
        private final boolean completed;
        private final Integer lastScore;
    }
}
