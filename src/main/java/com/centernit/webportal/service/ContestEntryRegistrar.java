package com.centernit.webportal.service;

import com.centernit.webportal.model.ContestEntry;
import com.centernit.webportal.model.ContestNomination;
import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.ContestEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** Регистрирует участника номинации после оплаты и выдаёт номер участника (001, 002…). */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContestEntryRegistrar {

    private final ContestEntryRepository entryRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    @Transactional
    public ContestEntry register(User user, ContestNomination nomination, CourseOrder order) {
        if (order != null) {
            var existing = entryRepository.findByOrderId(order.getId());
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        ContestEntry entry = new ContestEntry();
        entry.setUser(user);
        entry.setNomination(nomination);
        entry.setOrder(order);
        entry.setParticipantNumber(formatNumber(entryRepository.countByNominationId(nomination.getId()) + 1));
        entry.setCreatedAt(LocalDateTime.now(clock));
        ContestEntry saved = entryRepository.save(entry);

        notificationService.notify(user, NotificationType.CONTEST_REGISTERED,
                nomination.getTitleRu() + " · №" + saved.getParticipantNumber(), "/profile/contests");
        log.info("Contest entry: user={}, nomination={}, number={}", user.getId(), nomination.getId(),
                saved.getParticipantNumber());
        return saved;
    }

    static String formatNumber(long n) {
        return String.format("%03d", n);
    }
}
