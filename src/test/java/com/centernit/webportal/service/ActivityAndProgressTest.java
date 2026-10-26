package com.centernit.webportal.service;

import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ActivityAndProgressTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 28); // среда

    @Test
    void streakCountsConsecutiveDaysEndingToday() {
        Set<LocalDate> days = Set.of(TODAY, TODAY.minusDays(1), TODAY.minusDays(2), TODAY.minusDays(4));
        assertThat(ActivityService.streak(days, TODAY)).isEqualTo(3);
    }

    @Test
    void streakIsKeptUntilTheEndOfTodayIfYesterdayWasActive() {
        Set<LocalDate> days = Set.of(TODAY.minusDays(1), TODAY.minusDays(2));
        assertThat(ActivityService.streak(days, TODAY)).isEqualTo(2);
    }

    @Test
    void streakIsZeroAfterAMissedDay() {
        assertThat(ActivityService.streak(Set.of(TODAY.minusDays(2)), TODAY)).isZero();
    }

    @Test
    void weekStartsOnMonday() {
        assertThat(ActivityService.currentWeek(TODAY))
                .hasSize(7)
                .startsWith(LocalDate.of(2026, 10, 26))
                .endsWith(LocalDate.of(2026, 11, 1));
    }

    @Test
    void progressPercentFromLessonsAndQuiz() {
        assertThat(StudentDashboardService.progressPercent(progress(1, false), 10)).isZero();
        assertThat(StudentDashboardService.progressPercent(progress(6, false), 10)).isEqualTo(45);
        assertThat(StudentDashboardService.progressPercent(progress(11, false), 10)).isEqualTo(90);
        assertThat(StudentDashboardService.progressPercent(progress(3, true), 10)).isEqualTo(100);
        assertThat(StudentDashboardService.progressPercent(progress(3, false), 0)).isZero();
    }

    @Test
    void legacyFullNameIsSplitIntoParts() {
        User user = new User();
        user.setFullName("Иванов Иван Иванович");
        assertThat(ProfileService.nameParts(user)).containsExactly("Иванов", "Иван", "Иванович");
    }

    @Test
    void completenessGrowsWithFilledFields() {
        User user = new User();
        user.setUsername("a@b.kz");
        user.setIin("123456789012");
        String[] names = {"Иванов", "Иван", null};
        assertThat(ProfileService.completeness(user, names, 0)).isEqualTo(50);
        user.setRegion("Алматы");
        user.setPosition("Учитель");
        user.setWorkplace("Школа №1");
        assertThat(ProfileService.completeness(user, names, 1)).isEqualTo(100);
    }

    @Test
    void objectivesAreSplitIntoLinesWithoutBullets() {
        assertThat(CourseDetailsService.splitLines("1. Первая\n- Вторая\n\n• Третья\n8–9 классы"))
                .containsExactly("Первая", "Вторая", "Третья", "8–9 классы");
    }

    private static UserCourseProgress progress(int step, boolean completed) {
        UserCourseProgress p = new UserCourseProgress();
        p.setCurrentStepOrder(step);
        p.setCompleted(completed);
        return p;
    }
}
