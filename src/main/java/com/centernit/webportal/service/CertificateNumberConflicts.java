package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.model.OrleuSyncStatus;
import com.centernit.webportal.repository.CertificateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Разовая починка при старте: сертификаты сайта, выданные до перехода на диапазон 200001+
 * (раньше «10000 + id»), совпадали с номерами Telegram-бота. Им выдаётся номер из диапазона сайта;
 * PDF строится из базы, поэтому при следующем скачивании будет уже новый номер. В Өрлеу уходят заново.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CertificateNumberConflicts {

    private final CertificateRepository certificates;
    private final CertificateNumbering numbering;
    private final TransactionTemplate transactions;
    private final AppProperties properties;

    @EventListener(ApplicationReadyEvent.class)
    public void fixOnStartup() {
        try {
            List<Long> ids = transactions.execute(s -> certificates.findAll().stream()
                    .filter(c -> !CertificateNumbering.isSiteNumber(c.getCertificateNumber()))
                    .sorted(java.util.Comparator.comparing(Certificate::getId))
                    .map(Certificate::getId)
                    .collect(Collectors.toList()));
            if (ids != null) {
                ids.forEach(id -> transactions.executeWithoutResult(s -> renumber(id)));
            }
        } catch (RuntimeException e) {
            log.error("Could not move old certificate numbers to the site range", e);
        }
    }

    private void renumber(Long id) {
        Certificate c = certificates.findById(id).orElseThrow();
        String old = c.getCertificateNumber();
        c.setCertificateNumber(numbering.next());
        if (properties.getOrleu().isEnabled()) {
            c.setOrleuStatus(OrleuSyncStatus.PENDING);
            c.setOrleuAttempts(0);
        }
        log.warn("Certificate {} renumbered {} -> {} (site numbers are 200001+, below are Telegram bot numbers)",
                id, old, c.getCertificateNumber());
    }
}
