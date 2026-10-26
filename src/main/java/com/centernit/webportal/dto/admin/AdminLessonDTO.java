package com.centernit.webportal.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AdminLessonDTO {
    private final Long id;
    private final Integer stepOrder;
    private final String title;
    private final boolean hasVideo;
}
