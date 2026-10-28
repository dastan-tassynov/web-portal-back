package com.centernit.webportal.dto.quiz;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class QuizResultResponse {
    /** Курс сдан (с учётом прошлых попыток: однажды сданный курс не «разсдаётся»). */
    private final boolean completed;
    /** Сдана ли именно эта попытка. */
    private final boolean passed;
    private final int lastScore;
    private final int correctCount;
    private final int totalQuestions;
    private final int attemptsCount;
    /** Сколько попыток осталось; 0 при несданном курсе — тест заблокирован. */
    private final int attemptsLeft;
    private final int maxAttempts;
    private final int passingScorePercent;
}
