package com.centernit.webportal.dto.course;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PublicStatsDTO {
    private final long courses;
    private final long students;
    private final long completedCourses;
}
