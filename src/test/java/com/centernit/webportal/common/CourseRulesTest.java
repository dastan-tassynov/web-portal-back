package com.centernit.webportal.common;

import com.centernit.webportal.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseRulesTest {

    @Test
    void paidCourseNeedsAtLeast36AcademicHours() {
        assertThatThrownBy(() -> CourseRules.requireMinHours(35, false))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("36");
        assertThatCode(() -> CourseRules.requireMinHours(36, false)).doesNotThrowAnyException();
        assertThatCode(() -> CourseRules.requireMinHours(80, false)).doesNotThrowAnyException();
    }

    @Test
    void freeIntroCoursesAndUnsetHoursAreNotChecked() {
        assertThatCode(() -> CourseRules.requireMinHours(8, true)).doesNotThrowAnyException();
        assertThatCode(() -> CourseRules.requireMinHours(null, false)).doesNotThrowAnyException();
    }
}
