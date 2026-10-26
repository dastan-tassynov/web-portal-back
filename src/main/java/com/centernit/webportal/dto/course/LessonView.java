package com.centernit.webportal.dto.course;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LessonView {
    private final Long id;
    private final Integer stepOrder;
    private final String title;
    private final String textMaterial;
    /** Относительный URL видео с подписанным токеном; null — у урока нет видео. */
    private final String videoUrl;
}
