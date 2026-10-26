package com.centernit.webportal.dto;

import lombok.Data;

@Data
public class SubjectShortDTO {
    private Long id;

    private String title;

    private String description;

    private boolean hasAccess;

    private boolean isCompleted;

    private Integer attemptsCount;

    private Integer lastScore;
}
