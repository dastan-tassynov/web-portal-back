package com.centernit.webportal.service;

import com.centernit.webportal.common.PhoneNumbers;
import com.centernit.webportal.dto.course.ContactRequestDTO;
import com.centernit.webportal.dto.course.PublicStatsDTO;
import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.ContactRequest;
import com.centernit.webportal.repository.ContactRequestRepository;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import com.centernit.webportal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** Публичная главная: статистика и заявки из формы обратной связи. */
@Slf4j
@Service
@RequiredArgsConstructor
public class PublicSiteService {

    /** Не больше 5 заявок с одного IP за 10 минут — защита от спама. */
    private static final int MAX_REQUESTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(10);

    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final UserCourseProgressRepository progressRepository;
    private final ContactRequestRepository contactRepository;
    private final Clock clock;
    private final Map<String, Deque<Instant>> recentByIp = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    public PublicStatsDTO stats() {
        return new PublicStatsDTO(subjectRepository.count(), userRepository.count(), progressRepository.countByIsCompletedTrue());
    }

    @Transactional
    public void submitContactRequest(ContactRequestDTO dto, String ip) {
        if (StringUtils.hasText(dto.getWebsite())) {
            log.info("Contact request from bot ignored, ip={}", ip);
            return; // Делаем вид, что всё хорошо, чтобы бот не подбирал обход
        }
        checkRateLimit(ip);

        ContactRequest request = new ContactRequest();
        request.setName(dto.getName().trim());
        request.setPhone(PhoneNumbers.normalize(dto.getPhone()));
        request.setEmail(trimToNull(dto.getEmail()));
        request.setMessage(trimToNull(dto.getMessage()));
        request.setCreatedAt(LocalDateTime.now(clock));
        contactRepository.save(request);
        log.info("Contact request received: id={}", request.getId());
    }

    @Transactional(readOnly = true)
    public List<ContactRequestDTO> latestRequests() {
        return contactRepository.findTop200ByOrderByCreatedAtDesc().stream()
                .map(ContactRequestDTO::from).collect(Collectors.toList());
    }

    @Transactional
    public void setProcessed(Long id, boolean processed) {
        ContactRequest request = contactRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Заявка не найдена"));
        request.setProcessed(processed);
    }

    private void checkRateLimit(String ip) {
        Instant now = clock.instant();
        Deque<Instant> times = recentByIp.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && times.peekFirst().isBefore(now.minus(WINDOW))) {
                times.pollFirst();
            }
            if (times.size() >= MAX_REQUESTS) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Слишком много заявок. Попробуйте позже.");
            }
            times.addLast(now);
        }
        if (recentByIp.size() > 10_000) {
            recentByIp.clear(); // простая защита памяти от перебора IP
        }
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
