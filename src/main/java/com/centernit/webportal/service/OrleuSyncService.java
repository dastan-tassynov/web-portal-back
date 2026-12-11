package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.model.OrleuExchange;
import com.centernit.webportal.model.OrleuSyncStatus;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.CertificateRepository;
import com.centernit.webportal.repository.OrleuExchangeRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Передача студента в реестр (LMS) Өрлеу после сдачи итогового теста.
 * <ol>
 *     <li>сертификат выдаётся → статус PENDING, после коммита — отправка в фоне;</li>
 *     <li>реестр принял (или запись уже есть) → SENT, запоминаем pedId для будущих правок;</li>
 *     <li>сбой связи/сервера → RETRY, планировщик повторяет каждые 10 минут (до max-retries);</li>
 *     <li>реестр отклонил данные → FAILED, администратор правит данные и жмёт «Отправить заново».</li>
 * </ol>
 * Выдача сертификата студенту от реестра не зависит. Когда запускать — решает {@link OrleuSyncTriggers}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrleuSyncService {

    static final String FINAL_STATUS = "Завершен";
    /** Если дата зачисления неизвестна (старые записи) — обучение считаем двухнедельным. */
    static final int DEFAULT_DURATION_DAYS = 14;
    static final int DEFAULT_HOURS = 80;

    /** Часы для реестра: фиксированные из настроек (как в боте — 80) или часы курса. */
    static int reportedHours(Subject subject, AppProperties.Orleu cfg) {
        if (cfg.getReportedHours() != null) {
            return cfg.getReportedHours();
        }
        return subject.getHours() != null ? subject.getHours() : DEFAULT_HOURS;
    }

    private final CertificateRepository certificateRepository;
    private final OrleuExchangeRepository exchangeRepository;
    private final UserCourseProgressRepository progressRepository;
    private final OrleuClient orleuClient;
    private final AppProperties properties;
    private final Clock clock;

    /** Событие «сертификат выдан» — публикует CertificateService. */
    public static class CertificateIssued {
        private final Long certificateId;

        public CertificateIssued(Long certificateId) {
            this.certificateId = certificateId;
        }

        public Long getCertificateId() {
            return certificateId;
        }
    }

    /** Событие «администратор подтвердил смену ФИО» — нужно обновить записи в реестре. */
    public static class NameChanged {
        private final Long userId;

        public NameChanged(Long userId) {
            this.userId = userId;
        }

        public Long getUserId() {
            return userId;
        }
    }

    /** Отправить (или повторить) одного студента. Безопасно вызывать повторно. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public OrleuSyncStatus send(Long certificateId) {
        Certificate certificate = certificateRepository.findById(certificateId).orElse(null);
        if (certificate == null || certificate.getOrleuStatus() == OrleuSyncStatus.SENT) {
            return certificate == null ? null : OrleuSyncStatus.SENT;
        }
        AppProperties.Orleu cfg = properties.getOrleu();
        if (!cfg.isEnabled()) {
            certificate.setOrleuStatus(OrleuSyncStatus.SKIPPED);
            certificate.setOrleuError("Интеграция выключена в настройках");
            return OrleuSyncStatus.SKIPPED;
        }

        certificate.setOrleuAttempts((certificate.getOrleuAttempts() == null ? 0 : certificate.getOrleuAttempts()) + 1);
        List<String> problems = validate(certificate);
        if (!problems.isEmpty()) {
            return fail(certificate, OrleuSyncStatus.FAILED, "Не хватает данных: " + String.join("; ", problems));
        }

        Map<String, Object> row = buildRow(certificate, progressOf(certificate), cfg);
        OrleuClient.Result result = orleuClient.importListeners(List.of(row));
        record(certificate, "IMPORT", result);
        if (result.isAccepted()) {
            certificate.setOrleuStatus(OrleuSyncStatus.SENT);
            certificate.setOrleuError(result.getKind() == OrleuClient.Result.Kind.DUPLICATE ? result.getMessage() : null);
            certificate.setOrleuSentAt(LocalDateTime.now(clock));
            certificate.setOrleuPedId(findPedId(certificate).orElse(null));
            log.info("Orleu: certificate {} accepted (pedId={})", certificate.getCertificateNumber(), certificate.getOrleuPedId());
            return OrleuSyncStatus.SENT;
        }
        return fail(certificate, result.isRetryable() ? OrleuSyncStatus.RETRY : OrleuSyncStatus.FAILED, result.getMessage());
    }

    /** Повторная отправка администратором: счётчик попыток сбрасывается. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void resetForResend(Long certificateId) {
        certificateRepository.findById(certificateId).ifPresent(c -> {
            if (c.getOrleuStatus() != OrleuSyncStatus.SENT) {
                c.setOrleuStatus(OrleuSyncStatus.PENDING);
                c.setOrleuAttempts(0);
            }
        });
    }

    /** Кого пора отправить: новые и упавшие из-за связи (не больше max-retries попыток). */
    @Transactional(readOnly = true)
    public List<Long> idsToRetry() {
        return certificateRepository.findIdsForOrleuSync(
                List.of(OrleuSyncStatus.PENDING, OrleuSyncStatus.RETRY), properties.getOrleu().getMaxRetries());
    }

    /** После смены ФИО — PUT /update по каждой уже переданной записи с известным pedId. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateNames(Long userId) {
        if (!properties.getOrleu().isEnabled()) {
            return;
        }
        for (Certificate certificate : certificateRepository.findByUserIdAndOrleuStatus(userId, OrleuSyncStatus.SENT)) {
            if (certificate.getOrleuPedId() == null) {
                certificate.setOrleuPedId(findPedId(certificate).orElse(null));
            }
            if (certificate.getOrleuPedId() == null) {
                certificate.setOrleuError("ФИО изменено, но запись в реестре не найдена — обновите вручную");
                continue;
            }
            OrleuClient.Result result = orleuClient.update(certificate.getOrleuPedId(),
                    buildRow(certificate, progressOf(certificate), properties.getOrleu()));
            record(certificate, "UPDATE", result);
            certificate.setOrleuError(result.isAccepted() ? null : "Не удалось обновить ФИО в реестре: " + result.getMessage());
            log.info("Orleu: name update for certificate {} -> {}", certificate.getCertificateNumber(), result.getKind());
        }
    }

    // ------------------------------------------------------------------ данные для реестра

    /** Строка для POST /import (поля — по документации API Өрлеу). */
    static Map<String, Object> buildRow(Certificate certificate, Optional<UserCourseProgress> progress, AppProperties.Orleu cfg) {
        User user = certificate.getUser();
        Subject subject = certificate.getSubject();
        String[] name = nameParts(user);

        LocalDate end = certificate.getIssuedAt().toLocalDate();
        LocalDate start = progress.map(UserCourseProgress::getEnrolledAt)
                .map(LocalDateTime::toLocalDate)
                .orElse(end.minusDays(DEFAULT_DURATION_DAYS));
        if (!start.isBefore(end)) {
            start = end.minusDays(1); // реестр требует endingDate > startingDate
        }
        boolean kazakh = "kk".equalsIgnoreCase(certificate.getLang()) || "kz".equalsIgnoreCase(certificate.getLang());

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("surname", name[0]);
        row.put("name", name[1]);
        row.put("middleName", name[2]);
        row.put("iin", user.getIin());
        row.put("startingDate", isoDate(start));
        row.put("endingDate", isoDate(end));
        row.put("certificateNumber", certificate.getCertificateNumber());
        row.put("year", end.getYear());
        row.put("certificateDate", isoDate(end));
        progress.map(UserCourseProgress::getLastScore).ifPresent(score -> row.put("finalScore", score));
        row.put("finalStatus", FINAL_STATUS);
        row.put("formOfStudy", cfg.getFormOfStudy());
        row.put("formOfStudykz", cfg.getFormOfStudyKz());
        row.put("hours", reportedHours(subject, cfg));
        row.put("studyLanguage", kazakh ? "Казахский" : "Русский");
        row.put("studyLanguagekz", kazakh ? "Қазақ" : "Орыс");
        row.put("courseQualTypeId", cfg.getCourseQualTypeId());
        row.put("programmUnique", subject.getProgramCode());
        row.put("rowNumber", 0);
        return row;
    }

    /** Проверка до отправки — те же правила, что у реестра. */
    static List<String> validate(Certificate certificate) {
        List<String> problems = new ArrayList<>();
        User user = certificate.getUser();
        String[] name = nameParts(user);
        if (name[0].isEmpty() || name[1].isEmpty()) {
            problems.add("в профиле слушателя нет фамилии или имени");
        }
        if (user.getIin() == null || !user.getIin().matches("\\d{12}")) {
            problems.add("ИИН должен состоять из 12 цифр");
        }
        Subject subject = certificate.getSubject();
        if (!StringUtils.hasText(subject.getProgramCode())) {
            problems.add("у курса не указан код образовательной программы Өрлеу (programmUniqueCode)");
        }
        Integer hours = subject.getHours();
        if (hours != null && (hours < 1 || hours > 1000)) {
            problems.add("часы курса должны быть от 1 до 1000");
        }
        return problems;
    }

    /** Фамилия, имя, отчество — из отдельных полей профиля, иначе из ФИО одной строкой. */
    static String[] nameParts(User user) {
        if (StringUtils.hasText(user.getLastName()) && StringUtils.hasText(user.getFirstName())) {
            return new String[]{user.getLastName().trim(), user.getFirstName().trim(),
                    user.getMiddleName() == null ? "" : user.getMiddleName().trim()};
        }
        String[] parts = user.getFullName() == null ? new String[0] : user.getFullName().trim().split("\\s+");
        String middle = parts.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(parts, 2, parts.length)) : "";
        return new String[]{parts.length > 0 ? parts[0] : "", parts.length > 1 ? parts[1] : "", middle};
    }

    private static String isoDate(LocalDate date) {
        return date + "T00:00:00Z";
    }

    private Optional<UserCourseProgress> progressOf(Certificate certificate) {
        return progressRepository.findByUserIdAndSubjectId(certificate.getUser().getId(), certificate.getSubject().getId());
    }

    /** pedId записи: ищем по ИИН и коду программы запись с нашим номером сертификата. */
    private Optional<Long> findPedId(Certificate certificate) {
        try {
            for (JsonNode node : orleuClient.listener(certificate.getUser().getIin(), certificate.getSubject().getProgramCode())) {
                if (certificate.getCertificateNumber().equals(node.path("certificateNumber").asText()) && node.hasNonNull("pedId")) {
                    return Optional.of(node.get("pedId").asLong());
                }
            }
        } catch (RestClientException | IllegalStateException e) {
            log.warn("Orleu: pedId lookup failed for certificate {}: {}", certificate.getCertificateNumber(), e.getMessage());
        }
        return Optional.empty();
    }

    /** Запись в журнал обмена: что ушло и что ответил Өрлеу. */
    private void record(Certificate certificate, String action, OrleuClient.Result result) {
        try {
            OrleuExchange e = new OrleuExchange();
            e.setCertificate(certificate);
            e.setCreatedAt(LocalDateTime.now(clock));
            e.setAction(action);
            e.setMethod(result.getMethod());
            e.setUrl(cut(result.getUrl(), 500));
            e.setRequestBody(cut(result.getRequestBody(), 100_000));
            e.setHttpStatus(result.getStatus());
            e.setResponseBody(cut(result.getResponseBody(), 100_000));
            e.setOutcome(result.getKind().name());
            e.setMessage(cut(result.getMessage(), 1000));
            exchangeRepository.save(e);
        } catch (RuntimeException ex) {
            log.warn("Orleu: could not save exchange log for certificate {}: {}", certificate.getCertificateNumber(), ex.getMessage());
        }
    }

    private static String cut(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private OrleuSyncStatus fail(Certificate certificate, OrleuSyncStatus status, String message) {
        certificate.setOrleuStatus(status);
        certificate.setOrleuError(message.length() > 1000 ? message.substring(0, 1000) : message);
        log.warn("Orleu: certificate {} -> {}: {}", certificate.getCertificateNumber(), status, message);
        return status;
    }
}
