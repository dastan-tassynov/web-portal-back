package com.centernit.webportal.dto.course;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LessonCompleteResponse {
    private final int currentStepOrder;
    /** true — пройдены все уроки, можно открывать тест. */
    private final boolean courseLessonsFinished;
}
