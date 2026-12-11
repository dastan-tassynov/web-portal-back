package com.centernit.webportal.service;

import com.centernit.webportal.model.Role;
import com.centernit.webportal.model.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SurveyRequirementTest {

    private static User user(Role... roles) {
        User u = new User();
        for (Role r : roles) {
            u.getRoles().add(r);
        }
        return u;
    }

    @Test
    void listenersAndAdminsNeedTheSurveyBeforeACertificate() {
        assertThat(CertificateService.surveyMissing(user(Role.ROLE_USER))).isTrue();
        assertThat(CertificateService.surveyMissing(user(Role.ROLE_ADMIN))).isTrue();
    }

    @Test
    void superAdminsSkipTheSurvey() {
        assertThat(CertificateService.surveyMissing(user(Role.ROLE_SUPERADMIN))).isFalse();
    }

    @Test
    void filledSurveyUnlocksTheCertificate() {
        User u = user(Role.ROLE_USER);
        u.setSurveyCompletedAt(LocalDateTime.now());
        assertThat(CertificateService.surveyMissing(u)).isFalse();
    }
}
