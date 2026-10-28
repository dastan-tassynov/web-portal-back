package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Когда отправлять данные в Өрлеу: сразу после коммита выдачи сертификата (в фоне, чтобы не тормозить
 * ответ на сдачу теста), после подтверждения смены ФИО и раз в 10 минут — повтор неудачных.
 * Отдельный бин, чтобы вызовы шли через прокси и транзакции {@link OrleuSyncService} работали.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrleuSyncTriggers {

    private final OrleuSyncService syncService;
    private final AppProperties properties;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCertificateIssued(OrleuSyncService.CertificateIssued event) {
        safely(() -> syncService.send(event.getCertificateId()), "send " + event.getCertificateId());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNameChanged(OrleuSyncService.NameChanged event) {
        safely(() -> syncService.updateNames(event.getUserId()), "name update for user " + event.getUserId());
    }

    @Scheduled(fixedDelay = 600_000, initialDelay = 60_000)
    public void retryPending() {
        if (!properties.getOrleu().isEnabled()) {
            return;
        }
        for (Long id : syncService.idsToRetry()) {
            safely(() -> syncService.send(id), "retry " + id);
        }
    }

    private static void safely(Runnable action, String what) {
        try {
            action.run();
        } catch (RuntimeException e) {
            log.warn("Orleu {} failed: {}", what, e.getMessage());
        }
    }
}
