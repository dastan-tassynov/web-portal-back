package com.centernit.webportal.dto.course;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** Для страницы прохождения курса: расписание занятий и посткурсовое сопровождение. */
@Getter
@AllArgsConstructor
public class CourseSupportDTO {
    private final List<ScheduleItemDTO> schedule;
    /** Есть ли у курса материалы посткурсового сопровождения. */
    private final boolean hasPostCourse;
    /** Открыты ли они (курс сдан). */
    private final boolean postCourseAvailable;
    /** Сами материалы — только когда открыты. */
    private final String postCourseMaterials;
}
