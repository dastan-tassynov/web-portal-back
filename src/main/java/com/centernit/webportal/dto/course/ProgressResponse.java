package com.centernit.webportal.dto.course;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProgressResponse {
    private final int currentStepOrder;

    @JsonProperty("isCompleted")
    private final boolean completed;

    private final int lastScore;
    private final int attemptsCount;
    private final int attemptsLeft;
    /** Попытки кончились — тест откроет администратор. */
    private final boolean quizLocked;
}
