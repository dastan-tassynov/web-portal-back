package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.student.DashboardSummaryDTO;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.SubjectTranslation;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.repository.CertificateRepository;
import com.centernit.webportal.repository.EducationDocumentRepository;
import com.centernit.webportal.repository.LessonRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import com.centernit.webportal.model.CourseScheduleItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** «Главная» личного кабинета: серия дней, счётчики, неделя, мои курсы с прогрессом. */
@Service
@RequiredArgsConstructor
public class StudentDashboardService {

    private final UserCourseProgressRepository progressRepository;
    private final LessonRepository lessonRepository;
    private final EducationDocumentRepository documentRepository;
    private final LocalizedContentService localizedContent;
    private final ActivityService activityService;
    private final CertificateRepository certificateRepository;
    private final CourseScheduleService scheduleService;

    @Transactional(readOnly = true)
    public DashboardSummaryDTO summary(User user, Language language) {
        LocalDate today = activityService.today();
        Set<LocalDate> activeDays = activityService.activeDaysSince(user, today.minusDays(ActivityService.lookbackDays()));

        List<UserCourseProgress> progress = progressRepository.findByUserId(user.getId());
        List<Long> subjectIds = progress.stream().map(p -> p.getSubject().getId()).collect(Collectors.toList());
        Map<Long, Long> lessonCounts = new HashMap<>();
        if (!subjectIds.isEmpty()) {
            for (Object[] row : lessonRepository.countBySubjectIds(subjectIds)) {
                lessonCounts.put((Long) row[0], ((Number) row[1]).longValue());
            }
        }
        Map<Long, SubjectTranslation> translations = localizedContent.subjectTranslations(subjectIds, language);

        List<DashboardSummaryDTO.MyCourse> courses = progress.stream()
                .map(p -> {
                    Subject subject = p.getSubject();
                    return DashboardSummaryDTO.MyCourse.builder()
                            .id(subject.getId())
                            .title(localizedContent.subjectTitle(subject, translations.get(subject.getId())))
                            .progressPercent(progressPercent(p, lessonCounts.getOrDefault(subject.getId(), 0L)))
                            .completed(p.isCompleted())
                            .lastScore(p.getLastScore())
                            .build();
                })
                .collect(Collectors.toList());

        LocalDate from = today.minusDays(ActivityService.lookbackDays());
        List<DashboardSummaryDTO.CalendarEvent> events = new ArrayList<>();
        for (UserCourseProgress p : progress) {
            Subject subject = p.getSubject();
            String title = localizedContent.subjectTitle(subject, translations.get(subject.getId()));
            if (p.getEnrolledAt() != null && !p.getEnrolledAt().toLocalDate().isBefore(from)) {
                events.add(new DashboardSummaryDTO.CalendarEvent(p.getEnrolledAt().toLocalDate(), "ENROLLED", subject.getId(), title, null));
            }
            if (p.getLastAttemptDate() != null && !p.getLastAttemptDate().toLocalDate().isBefore(from)) {
                events.add(new DashboardSummaryDTO.CalendarEvent(p.getLastAttemptDate().toLocalDate(), "TEST", subject.getId(), title, p.getLastScore()));
            }
        }
        for (Certificate c : certificateRepository.findByUserIdOrderByIssuedAtDesc(user.getId())) {
            if (c.getIssuedAt() == null || c.getIssuedAt().toLocalDate().isBefore(from)) continue;
            Subject subject = c.getSubject();
            String title = subject == null ? "" : localizedContent.subjectTitle(subject, translations.get(subject.getId()));
            events.add(new DashboardSummaryDTO.CalendarEvent(c.getIssuedAt().toLocalDate(), "CERTIFICATE",
                    subject == null ? null : subject.getId(), title, null));
        }
        // Занятия по расписанию курсов слушателя — и прошедшие (за год), и будущие
        Map<Long, String> courseTitles = courses.stream()
                .collect(Collectors.toMap(DashboardSummaryDTO.MyCourse::getId, DashboardSummaryDTO.MyCourse::getTitle, (a, b) -> a));
        for (CourseScheduleItem item : scheduleService.forSubjects(subjectIds)) {
            LocalDate day = item.getStartsAt().toLocalDate();
            if (day.isBefore(from)) continue;
            Long courseId = item.getSubject().getId();
            events.add(new DashboardSummaryDTO.CalendarEvent(day, "CLASS", courseId, item.getTitle(), null,
                    item.getStartsAt().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")),
                    courseTitles.get(courseId), item.getType(), item.getLink()));
        }
        events.sort(Comparator.comparing(DashboardSummaryDTO.CalendarEvent::getDate).reversed());

        int completed = (int) progress.stream().filter(UserCourseProgress::isCompleted).count();
        String[] nameParts = ProfileService.nameParts(user);

        return DashboardSummaryDTO.builder()
                .today(today)
                .streakDays(ActivityService.streak(activeDays, today))
                .completedCount(completed)
                .inProgressCount(progress.size() - completed)
                .week(ActivityService.currentWeek(today).stream()
                        .map(day -> new DashboardSummaryDTO.WeekDay(day, activeDays.contains(day)))
                        .collect(Collectors.toList()))
                .courses(courses)
                .profileCompleteness(ProfileService.completeness(user, nameParts, documentRepository.countByUserId(user.getId())))
                .regionMissing(!StringUtils.hasText(user.getRegion()))
                .surveyCompleted(user.getSurveyCompletedAt() != null)
                .activeDays(activeDays.stream().sorted().collect(Collectors.toList()))
                .events(events)
                .build();
    }

    /**
     * Прогресс курса: уроки дают до 90%, сдача теста — оставшиеся 10%.
     * currentStepOrder — номер открытого урока, значит пройдено (current − 1) уроков.
     */
    static int progressPercent(UserCourseProgress progress, long lessonCount) {
        if (progress.isCompleted()) {
            return 100;
        }
        if (lessonCount <= 0) {
            return 0;
        }
        int step = progress.getCurrentStepOrder() == null ? 1 : progress.getCurrentStepOrder();
        long done = Math.min(Math.max(step - 1, 0), lessonCount);
        return (int) (done * 90 / lessonCount);
    }
}
