package com.centernit.webportal.dto.course;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

/** Занятие из расписания курса. link — только для слушателей курса (иначе null). */
@Getter
@AllArgsConstructor
public class ScheduleItemDTO {
    private final Long id;
    private final LocalDateTime startsAt;
    private final Integer durationMinutes;
    private final String type;
    private final String title;
    private final String link;
}
