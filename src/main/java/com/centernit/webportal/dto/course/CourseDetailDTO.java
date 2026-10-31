package com.centernit.webportal.dto.course;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

/** Публичная страница курса. Блок viewer заполнен, только если пользователь вошёл. */
@Getter
@Builder
public class CourseDetailDTO {
    private final Long id;
    private final String title;
    private final String description;
    private final List<String> objectives;
    private final String programCode;
    private final Long directionId;
    private final String directionTitle;
    /** Группа каталога: предмет из Өрлеу (S…) или OTHER — код курса не найден в справочнике Өрлеу. */
    private final String groupKey;
    /** Название группы (предмет) на языке посетителя; для OTHER — null. */
    private final String groupTitle;
    private final Integer hours;
    private final BigDecimal price;
    @JsonProperty("free")
    private final boolean free;
    private final int lessonCount;
    @JsonProperty("hasPlan")
    private final boolean hasPlan;
    private final List<Author> authors;
    /** Расписание занятий (п. 24.3); ссылки на встречи — только слушателям курса. */
    private final List<ScheduleItemDTO> schedule;
    /** У курса есть материалы посткурсового сопровождения (п. 24.4). */
    @JsonProperty("hasPostCourse")
    private final boolean hasPostCourse;
    private final Viewer viewer;

    @Getter
    @AllArgsConstructor
    public static class Author {
        private final String fullName;
        private final String position;
    }

    @Getter
    @AllArgsConstructor
    public static class Viewer {
        @JsonProperty("hasAccess")
        private final boolean hasAccess;
        @JsonProperty("enrolled")
        private final boolean enrolled;
        @JsonProperty("isCompleted")
        private final boolean completed;
        private final int progressPercent;
    }
}
