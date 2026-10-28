package com.centernit.webportal.service;

import com.centernit.webportal.common.PhoneNumbers;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.support.NameChangeDTO;
import com.centernit.webportal.dto.support.QuizLockedDTO;
import com.centernit.webportal.dto.support.StudentAdminDTO;
import com.centernit.webportal.dto.support.UpdateStudentRequest;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.ForbiddenException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.ApplicationStatus;
import com.centernit.webportal.model.NameChangeRequest;
import com.centernit.webportal.model.Notification;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.ProfileNames;
import com.centernit.webportal.model.Role;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.NameChangeRequestRepository;
import com.centernit.webportal.repository.NotificationRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import com.centernit.webportal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Поддержка студентов — то, что администратор делал в Telegram-боте:
 * найти человека, поправить ФИО/ИИН, выдать или забрать курс, подтвердить смену ФИО, сделать рассылку.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminSupportService {

    private static final int SEARCH_LIMIT = 50;
    private static final int BATCH = 500;

    private final UserRepository userRepository;
    private final UserCourseProgressRepository progressRepository;
    private final NameChangeRequestRepository nameChangeRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;
    private final CourseAccessService accessService;
    private final AppProperties properties;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<StudentAdminDTO> search(String query) {
        String q = query == null ? "" : query.trim();
        if (q.length() < 3) {
            throw new BadRequestException("Введите минимум 3 символа: ИИН, e-mail, телефон или фамилию");
        }
        return userRepository.search(q, PageRequest.of(0, SEARCH_LIMIT)).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public StudentAdminDTO get(Long userId) {
        return toDto(getUser(userId));
    }

    @Transactional
    public StudentAdminDTO update(User actor, Long userId, UpdateStudentRequest request) {
        User user = getEditableUser(actor, userId);
        String iin = request.getIin().trim();
        if (userRepository.existsByIinAndIdNot(iin, userId)) {
            throw new ConflictException("Этот ИИН уже указан у другого пользователя");
        }
        user.setLastName(request.getLastName().trim());
        user.setFirstName(request.getFirstName().trim());
        user.setMiddleName(StringUtils.hasText(request.getMiddleName()) ? request.getMiddleName().trim() : null);
        user.setFullName(ProfileNames.join(user.getLastName(), user.getFirstName(), user.getMiddleName()));
        user.setIin(iin);
        user.setPhoneNumber(PhoneNumbers.normalize(request.getPhoneNumber()));
        events.publishEvent(new OrleuSyncService.NameChanged(user.getId()));
        log.info("Student data edited: user={} by admin={}", userId, actor.getId());
        return toDto(user);
    }

    /** Выдать курс без оплаты (оплата по счёту, грант и т.п.). */
    @Transactional
    public StudentAdminDTO grantCourse(User actor, Long userId, Long subjectId) {
        User user = getUser(userId);
        Subject subject = accessService.getSubject(subjectId);
        accessService.enroll(user, subject);
        log.info("Course granted: user={}, subject={} by admin={}", userId, subjectId, actor.getId());
        return toDto(user);
    }

    @Transactional
    public StudentAdminDTO revokeCourse(User actor, Long userId, Long subjectId) {
        User user = getUser(userId);
        UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(userId, subjectId)
                .orElseThrow(() -> new NotFoundException("Курс не выдан"));
        if (progress.isCompleted()) {
            throw new ConflictException("Курс уже пройден и сертификат выдан — забрать нельзя");
        }
        progressRepository.delete(progress);
        log.info("Course revoked: user={}, subject={} by admin={}", userId, subjectId, actor.getId());
        return toDto(user);
    }

    // ------------------------------------------------------------------ попытки теста

    @Transactional(readOnly = true)
    public List<QuizLockedDTO> quizLocked() {
        return progressRepository.findQuizLocked(properties.getQuiz().getMaxAttempts()).stream()
                .map(p -> QuizLockedDTO.builder()
                        .userId(p.getUser().getId())
                        .fullName(p.getUser().getDisplayName())
                        .email(p.getUser().getUsername())
                        .phone(p.getUser().getPhoneNumber())
                        .subjectId(p.getSubject().getId())
                        .subjectTitle(p.getSubject().getTitle())
                        .attemptsUsed(p.getAttemptsCount() == null ? 0 : p.getAttemptsCount())
                        .lastScore(p.getLastScore())
                        .lastAttemptDate(p.getLastAttemptDate())
                        .build())
                .collect(Collectors.toList());
    }

    /** Открыть тест заново: ещё max-attempts попыток сверх уже использованных. */
    @Transactional
    public StudentAdminDTO unlockQuiz(User actor, Long userId, Long subjectId) {
        UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(userId, subjectId)
                .orElseThrow(() -> new NotFoundException("Курс не выдан"));
        if (progress.isCompleted()) {
            throw new ConflictException("Курс уже сдан");
        }
        int used = progress.getAttemptsCount() == null ? 0 : progress.getAttemptsCount();
        progress.setAttemptsAllowed(used + properties.getQuiz().getMaxAttempts());
        notificationService.notify(progress.getUser(), NotificationType.QUIZ_UNLOCKED,
                progress.getSubject().getTitle(), "/quiz/" + subjectId);
        log.info("Quiz unlocked: user={}, subject={}, allowed={} by admin={}",
                userId, subjectId, progress.getAttemptsAllowed(), actor.getId());
        return toDto(progress.getUser());
    }

    // ------------------------------------------------------------------ смена ФИО

    @Transactional(readOnly = true)
    public List<NameChangeDTO> pendingNameChanges() {
        return nameChangeRepository.findByStatusWithUser(ApplicationStatus.NEW).stream()
                .map(r -> NameChangeDTO.builder()
                        .id(r.getId())
                        .userId(r.getUser().getId())
                        .email(r.getUser().getUsername())
                        .iin(r.getUser().getIin())
                        .oldFullName(r.getOldFullName())
                        .newFullName(r.getNewFullName())
                        .status(r.getStatus())
                        .createdAt(r.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public void decideNameChange(User actor, Long requestId, boolean approved, String comment) {
        NameChangeRequest request = nameChangeRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Заявка не найдена"));
        if (request.getStatus() != ApplicationStatus.NEW) {
            throw new ConflictException("Заявка уже рассмотрена");
        }
        User user = request.getUser();
        request.setStatus(approved ? ApplicationStatus.APPROVED : ApplicationStatus.REJECTED);
        request.setAdminComment(StringUtils.hasText(comment) ? comment.trim() : null);
        request.setDecidedAt(LocalDateTime.now(clock));
        if (approved) {
            user.setLastName(request.getLastName());
            user.setFirstName(request.getFirstName());
            user.setMiddleName(request.getMiddleName());
            user.setFullName(request.getNewFullName());
            // ФИО в реестре Өрлеу обновится после коммита
            events.publishEvent(new OrleuSyncService.NameChanged(user.getId()));
        }
        notificationService.notify(user,
                approved ? NotificationType.NAME_CHANGE_APPROVED : NotificationType.NAME_CHANGE_REJECTED,
                approved ? request.getNewFullName() : request.getAdminComment(), "/profile/account");
        log.info("Name change {}: request={} by admin={}", approved ? "approved" : "rejected", requestId, actor.getId());
    }

    // ------------------------------------------------------------------ рассылка

    /** Объявление всем пользователям — приходит в «Уведомления» кабинета. */
    @Transactional
    public int announce(User actor, String text) {
        String message = text.trim();
        LocalDateTime now = LocalDateTime.now(clock);
        List<Long> ids = userRepository.findAllIds();
        List<Notification> batch = new ArrayList<>(BATCH);
        for (Long id : ids) {
            Notification n = new Notification();
            n.setUser(userRepository.getReferenceById(id));
            n.setType(NotificationType.ANNOUNCEMENT);
            n.setParam(message);
            n.setCreatedAt(now);
            batch.add(n);
            if (batch.size() == BATCH) {
                notificationRepository.saveAll(batch);
                batch.clear();
            }
        }
        notificationRepository.saveAll(batch);
        log.info("Announcement sent to {} users by admin={}", ids.size(), actor.getId());
        return ids.size();
    }

    // ------------------------------------------------------------------ helpers

    private StudentAdminDTO toDto(User user) {
        List<StudentAdminDTO.Course> courses = progressRepository.findByUserId(user.getId()).stream()
                .map(p -> new StudentAdminDTO.Course(p.getSubject().getId(), p.getSubject().getTitle(), p.isCompleted(),
                        p.getAttemptsCount() == null ? 0 : p.getAttemptsCount(),
                        p.attemptsLeft(properties.getQuiz().getMaxAttempts()),
                        p.isQuizLocked(properties.getQuiz().getMaxAttempts())))
                .collect(Collectors.toList());
        return StudentAdminDTO.builder()
                .id(user.getId())
                .email(user.getUsername())
                .fullName(user.getFullName())
                .lastName(user.getLastName())
                .firstName(user.getFirstName())
                .middleName(user.getMiddleName())
                .iin(user.getIin())
                .phoneNumber(user.getPhoneNumber())
                .staff(user.isStaff())
                .surveyCompleted(user.getSurveyCompletedAt() != null)
                .courses(courses)
                .build();
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    /** Данные сотрудников правит только суперадмин. */
    private User getEditableUser(User actor, Long userId) {
        User user = getUser(userId);
        if (user.isStaff() && !actor.hasRole(Role.ROLE_SUPERADMIN)) {
            throw new ForbiddenException("Данные сотрудника может изменить только суперадминистратор");
        }
        return user;
    }
}
