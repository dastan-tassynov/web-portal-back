package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.orleu.OrleuCertificateDTO;
import com.centernit.webportal.dto.orleu.OrleuExchangeDTO;
import com.centernit.webportal.dto.orleu.OrleuOverviewDTO;
import com.centernit.webportal.dto.orleu.OrleuProgramDTO;
import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.model.OrleuProgram;
import com.centernit.webportal.model.OrleuSyncStatus;
import com.centernit.webportal.repository.CertificateRepository;
import com.centernit.webportal.repository.OrleuExchangeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.stream.Collectors;

/** Админка интеграции с Өрлеу: статус, проблемные записи, повтор, справочник программ. */
@Service
@RequiredArgsConstructor
public class OrleuAdminService {

    private final CertificateRepository certificateRepository;
    private final OrleuExchangeRepository exchangeRepository;
    private final OrleuSyncService syncService;
    private final OrleuClient orleuClient;
    private final OrleuProgramService programService;
    private final AppProperties properties;

    @Transactional(readOnly = true)
    public OrleuOverviewDTO overview() {
        AppProperties.Orleu cfg = properties.getOrleu();
        return OrleuOverviewDTO.builder()
                .enabled(cfg.isEnabled())
                .baseUrl(cfg.getBaseUrl())
                .bin(cfg.getBin())
                .courseQualTypeId(cfg.getCourseQualTypeId())
                .sentCount(certificateRepository.countByOrleuStatus(OrleuSyncStatus.SENT))
                .pendingCount(certificateRepository.countByOrleuStatus(OrleuSyncStatus.PENDING))
                .retryCount(certificateRepository.countByOrleuStatus(OrleuSyncStatus.RETRY))
                .failedCount(certificateRepository.countByOrleuStatus(OrleuSyncStatus.FAILED))
                .problems(certificateRepository.findByOrleuStatusInOrderByIssuedAtDesc(List.of(
                                OrleuSyncStatus.PENDING, OrleuSyncStatus.RETRY, OrleuSyncStatus.FAILED, OrleuSyncStatus.SKIPPED))
                        .stream().map(OrleuAdminService::toDto).collect(Collectors.toList()))
                .recent(certificateRepository.findTop30ByOrleuStatusOrderByOrleuSentAtDesc(OrleuSyncStatus.SENT)
                        .stream().map(OrleuAdminService::toDto).collect(Collectors.toList()))
                .build();
    }

    /** Журнал обмена по сертификату: что отправили и что ответил Өрлеу (последние 20, новые сверху). */
    @Transactional(readOnly = true)
    public List<OrleuExchangeDTO> exchanges(Long certificateId) {
        if (!certificateRepository.existsById(certificateId)) {
            throw new NotFoundException("Сертификат не найден");
        }
        return exchangeRepository.findTop20ByCertificateIdOrderByCreatedAtDesc(certificateId).stream()
                .map(e -> OrleuExchangeDTO.builder()
                        .id(e.getId())
                        .createdAt(e.getCreatedAt())
                        .action(e.getAction())
                        .method(e.getMethod())
                        .url(e.getUrl())
                        .requestBody(e.getRequestBody())
                        .httpStatus(e.getHttpStatus())
                        .responseBody(e.getResponseBody())
                        .outcome(e.getOutcome())
                        .message(e.getMessage())
                        .build())
                .collect(Collectors.toList());
    }

    /** «Отправить заново» — после правки данных (ИИН, ФИО, код программы курса). */
    public OrleuCertificateDTO resend(Long certificateId) {
        syncService.resetForResend(certificateId);
        syncService.send(certificateId);
        return certificateRepository.findById(certificateId).map(OrleuAdminService::toDto)
                .orElseThrow(() -> new NotFoundException("Сертификат не найден"));
    }

    /** Проверка связи и токена: справочник типов курсов. */
    public List<String> ping() {
        return call(() -> orleuClient.courseTypes().stream()
                .map(n -> n.path("id").asText() + " — " + n.path("nameRu").asText())
                .collect(Collectors.toList()));
    }

    /** Программы организации (копия /op, обновляется раз в сутки) — чтобы выбрать код курса без опечаток. */
    public List<OrleuProgramDTO> programs() {
        List<OrleuProgram> programs = programService.all();
        if (programs.isEmpty() && properties.getOrleu().isEnabled()) {
            call(programService::sync);
            programs = programService.all();
        }
        return programs.stream()
                .map(p -> new OrleuProgramDTO(p.getCode(), p.getName(), p.getSubjectRu(), p.isEnabled()))
                .collect(Collectors.toList());
    }

    /** «Обновить из Өрлеу» — не дожидаясь ночной синхронизации. */
    public OrleuProgramService.SyncResult syncPrograms() {
        return call(programService::sync);
    }

    private static OrleuCertificateDTO toDto(Certificate c) {
        return OrleuCertificateDTO.builder()
                .id(c.getId())
                .certificateNumber(c.getCertificateNumber())
                .issuedAt(c.getIssuedAt())
                .userId(c.getUser().getId())
                .fullName(c.getUser().getDisplayName())
                .iin(c.getUser().getIin())
                .subjectTitle(c.getSubject().getTitle())
                .programCode(c.getSubject().getProgramCode())
                .status(c.getOrleuStatus())
                .error(c.getOrleuError())
                .attempts(c.getOrleuAttempts())
                .sentAt(c.getOrleuSentAt())
                .build();
    }

    private <T> T call(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (IllegalStateException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        } catch (HttpStatusCodeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Өрлеу ответил HTTP " + e.getRawStatusCode());
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Нет связи с Өрлеу: " + e.getMessage());
        }
    }
}
