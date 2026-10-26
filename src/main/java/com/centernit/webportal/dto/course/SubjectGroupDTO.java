package com.centernit.webportal.dto.course;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** Курсы, сгруппированные по образовательной программе. */
@Getter
@AllArgsConstructor
public class SubjectGroupDTO {
    private final String programCode;
    private final String groupTitle;
    private final List<SubjectShortDTO> courses;
}
