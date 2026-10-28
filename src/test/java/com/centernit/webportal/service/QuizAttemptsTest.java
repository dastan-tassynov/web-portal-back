package com.centernit.webportal.service;

import com.centernit.webportal.model.UserCourseProgress;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Три попытки теста, затем блокировка до разблокировки администратором (+3 попытки). */
class QuizAttemptsTest {

    private static final int MAX = 3;

    private static UserCourseProgress progress(int used, Integer allowed, boolean completed) {
        UserCourseProgress p = new UserCourseProgress();
        p.setAttemptsCount(used);
        p.setAttemptsAllowed(allowed);
        p.setCompleted(completed);
        return p;
    }

    @Test
    void lockedAfterThreeFailedAttempts() {
        assertThat(progress(2, null, false).isQuizLocked(MAX)).isFalse();
        assertThat(progress(2, null, false).attemptsLeft(MAX)).isEqualTo(1);
        assertThat(progress(3, null, false).isQuizLocked(MAX)).isTrue();
    }

    @Test
    void adminUnlockGivesThreeMoreAttempts() {
        UserCourseProgress p = progress(3, 6, false);
        assertThat(p.isQuizLocked(MAX)).isFalse();
        assertThat(p.attemptsLeft(MAX)).isEqualTo(3);
        p.setAttemptsCount(6);
        assertThat(p.isQuizLocked(MAX)).isTrue();
    }

    @Test
    void passedCourseIsNeverLocked() {
        assertThat(progress(3, null, true).isQuizLocked(MAX)).isFalse();
    }
}
