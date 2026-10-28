package com.centernit.webportal.dto.support;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/** Карточка слушателя для поддержки (админка): данные для сертификата и доступы к курсам. */
@Getter
@Builder
public class StudentAdminDTO {
    private final Long id;
    private final String email;
    private final String fullName;
    private final String lastName;
    private final String firstName;
    private final String middleName;
    private final String iin;
    private final String phoneNumber;
    private final boolean staff;
    private final boolean surveyCompleted;
    private final List<Course> courses;

    @Getter
    @AllArgsConstructor
    public static class Course {
        private final Long subjectId;
        private final String title;
        private final boolean completed;
        private final int attemptsUsed;
        private final int attemptsLeft;
        /** Попытки теста закончились — нужна разблокировка. */
        private final boolean quizLocked;
    }
}
