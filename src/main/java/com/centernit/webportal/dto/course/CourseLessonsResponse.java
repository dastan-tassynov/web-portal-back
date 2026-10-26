package com.centernit.webportal.dto.course;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CourseLessonsResponse {
    private final Long subjectId;
    private final String subjectTitle;
    private final String subjectDescription;
    private final List<LessonView> lessons;
}
