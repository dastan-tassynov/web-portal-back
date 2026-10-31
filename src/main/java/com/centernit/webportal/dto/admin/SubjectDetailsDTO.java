package com.centernit.webportal.dto.admin;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SubjectDetailsDTO {
    private final Long id;
    private final Long directionId;
    private final String programCode;
    private final Integer hours;
    private final String objectives;
    private final String postCourseMaterials;
    private final List<SubjectDetailsRequest.Author> authors;
    private final boolean hasPlan;
}
