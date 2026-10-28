package com.centernit.webportal.dto.support;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/** Слушатель, у которого закончились попытки теста. */
@Getter
@Builder
public class QuizLockedDTO {
    private final Long userId;
    private final String fullName;
    private final String email;
    private final String phone;
    private final Long subjectId;
    private final String subjectTitle;
    private final int attemptsUsed;
    private final Integer lastScore;
    private final LocalDateTime lastAttemptDate;
}
