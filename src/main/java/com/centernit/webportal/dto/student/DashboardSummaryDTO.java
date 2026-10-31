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
    /** Анкета студента пройдена (нужна перед началом обучения). */
    private final boolean surveyCompleted;
    /** Дни с учебной активностью за последний год — для календаря. */
    private final List<LocalDate> activeDays;
    /** События по дням (запись на курс, попытка теста, сертификат) — показываются при клике на день. */
    private final List<CalendarEvent> events;

    @Getter
    @AllArgsConstructor
    public static class CalendarEvent {
        private final LocalDate date;
        /** ENROLLED | TEST | CERTIFICATE | CLASS (занятие по расписанию) */
        private final String type;
        private final Long courseId;
        private final String title;
        /** Результат теста, % (для TEST). */
        private final Integer score;
        /** Время начала «HH:mm» (для CLASS). */
        private final String time;
        /** Курс занятия (для CLASS; в title — тема занятия). */
        private final String courseTitle;
        /** Тип занятия: LECTURE | WEBINAR | CONSULTATION | SELF_STUDY | TEST (для CLASS). */
        private final String classType;
        /** Ссылка на встречу (для CLASS). */
        private final String link;

        public CalendarEvent(LocalDate date, String type, Long courseId, String title, Integer score) {
            this(date, type, courseId, title, score, null, null, null, null);
        }
    }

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
