package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Данные для реестра Өрлеу (поля по документации API) и разбор ответов. */
class OrleuSyncTest {

    private static Certificate certificate(String lastName, String iin, String programCode) {
        User user = new User();
        user.setLastName(lastName);
        user.setFirstName("Айгерим");
        user.setMiddleName("Болатовна");
        user.setFullName(lastName + " Айгерим Болатовна");
        user.setIin(iin);
        Subject subject = new Subject();
        subject.setTitle("Курс");
        subject.setHours(72);
        subject.setProgramCode(programCode);
        Certificate c = new Certificate();
        c.setUser(user);
        c.setSubject(subject);
        c.setCertificateNumber("10042");
        c.setIssuedAt(LocalDateTime.of(2026, 10, 28, 15, 0));
        c.setLang("kk");
        return c;
    }

    @Test
    void rowContainsRequiredRegistryFields() {
        UserCourseProgress progress = new UserCourseProgress();
        progress.setEnrolledAt(LocalDateTime.of(2026, 10, 10, 9, 0));
        progress.setLastScore(85);

        Map<String, Object> row = OrleuSyncService.buildRow(certificate("Серікова", "990101123456", "OP-2024-001"),
                Optional.of(progress), new AppProperties.Orleu());

        assertThat(row).containsEntry("surname", "Серікова")
                .containsEntry("name", "Айгерим")
                .containsEntry("middleName", "Болатовна")
                .containsEntry("iin", "990101123456")
                .containsEntry("startingDate", "2026-10-10T00:00:00Z")
                .containsEntry("endingDate", "2026-10-28T00:00:00Z")
                .containsEntry("certificateNumber", "10042")
                .containsEntry("year", 2026)
                .containsEntry("hours", 80)
                .containsEntry("finalScore", 85)
                .containsEntry("finalStatus", "Завершен")
                .containsEntry("studyLanguage", "Казахский")
                .containsEntry("courseQualTypeId", 2)
                .containsEntry("programmUnique", "OP-2024-001");
    }

    @Test
    void startDateFallsBackAndStaysBeforeEndDate() {
        Map<String, Object> row = OrleuSyncService.buildRow(certificate("Иванов", "990101123456", "OP"),
                Optional.empty(), new AppProperties.Orleu());
        assertThat(row.get("startingDate")).isEqualTo("2026-10-14T00:00:00Z");

        UserCourseProgress sameDay = new UserCourseProgress();
        sameDay.setEnrolledAt(LocalDateTime.of(2026, 10, 28, 8, 0));
        row = OrleuSyncService.buildRow(certificate("Иванов", "990101123456", "OP"), Optional.of(sameDay), new AppProperties.Orleu());
        assertThat(row.get("startingDate")).isEqualTo("2026-10-27T00:00:00Z");
    }

    @Test
    void validationCatchesWhatRegistryWouldReject() {
        assertThat(OrleuSyncService.validate(certificate("Иванов", "990101123456", "OP"))).isEmpty();
        assertThat(OrleuSyncService.validate(certificate("Иванов", "12345", null))).hasSize(2);
    }

    @Test
    void nameSplitsFromLegacyFullName() {
        User user = new User();
        user.setFullName("Иванов Иван Иванович");
        assertThat(OrleuSyncService.nameParts(user)).containsExactly("Иванов", "Иван", "Иванович");
    }

    @Test
    void duplicateIsSuccessOtherValidationErrorsAreNot() {
        ObjectMapper mapper = new ObjectMapper();
        OrleuClient.Result duplicate = OrleuClient.Result.http(400, "[{\"ColumnName\":\"Duplicate\",\"ColumnItems\":[0]}]", mapper);
        assertThat(duplicate.isAccepted()).isTrue();

        OrleuClient.Result rejected = OrleuClient.Result.http(400, "[{\"ColumnName\":\"IIN\",\"ColumnItems\":[0]}]", mapper);
        assertThat(rejected.isAccepted()).isFalse();
        assertThat(rejected.isRetryable()).isFalse();
        assertThat(rejected.getMessage()).contains("IIN");

        assertThat(OrleuClient.Result.http(503, "", mapper).isRetryable()).isTrue();
        assertThat(OrleuClient.Result.http(401, "", mapper).isRetryable()).isTrue();
    }

    @Test
    void hoursAreFixedLikeTheBotUnlessTurnedOff() {
        AppProperties.Orleu cfg = new AppProperties.Orleu();
        com.centernit.webportal.model.Subject subject = new com.centernit.webportal.model.Subject();
        subject.setHours(72);
        assertThat(OrleuSyncService.reportedHours(subject, cfg)).isEqualTo(80);
        cfg.setReportedHours(null);
        assertThat(OrleuSyncService.reportedHours(subject, cfg)).isEqualTo(72);
    }

    @Test
    void currentRejectionFormatNamesTheBadField() {
        String body = "{\"message\":\"Ошибка валидации импортируемых данных\",\"totalRows\":1,\"validation\":["
                + "{\"columnItems\":[],\"columnName\":\"Surname\"},{\"columnItems\":[1],\"columnName\":\"IIN\"},"
                + "{\"columnItems\":[],\"columnName\":\"Hour\"}],\"qDuplicateRows\":[]}";
        OrleuClient.Result result = OrleuClient.Result.http(400, body, new ObjectMapper());
        assertThat(result.getKind()).isEqualTo(OrleuClient.Result.Kind.REJECTED);
        assertThat(result.getMessage()).endsWith("ошибки в полях: IIN");
        assertThat(result.getResponseBody()).isEqualTo(body);
    }

    @Test
    void duplicateInCurrentFormatCountsAsAccepted() {
        String body = "{\"validation\":[{\"columnItems\":[],\"columnName\":\"IIN\"}],\"qDuplicateRows\":[1]}";
        assertThat(OrleuClient.Result.http(400, body, new ObjectMapper()).isAccepted()).isTrue();
    }
}
