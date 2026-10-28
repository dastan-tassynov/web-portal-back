package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.course.LessonCompleteResponse;
import com.centernit.webportal.dto.course.ProgressResponse;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Lesson;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.LessonRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Прохождение уроков. Прогресс двигается только вперёд и максимум на один шаг за раз:
 * нельзя «перепрыгнуть» уроки, подменив номер шага в запросе, и нельзя случайно
 * откатить прогресс, перечитывая старый урок.
 */
@Service
@RequiredArgsConstructor
public class ProgressService {

    private final UserCourseProgressRepository progressRepository;
    private final LessonRepository lessonRepository;
    private final CourseAccessService accessService;
    private final ActivityService activityService;
    private final AppProperties properties;

    @Transactional(readOnly = true)
    public ProgressResponse getProgress(User user, Long subjectId) {
        return progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                .map(this::toResponse)
                .orElseGet(() -> ProgressResponse.builder()
                        .currentStepOrder(1)
                        .completed(false)
                        .lastScore(0)
                        .attemptsCount(0)
                        .attemptsLeft(properties.getQuiz().getMaxAttempts())
                        .build());
    }

    /** Студент открыл следующий урок с номером {@code requestedStep}. */
    @Transactional
    public ProgressResponse advanceToStep(User user, Long subjectId, int requestedStep) {
        Subject subject = accessService.getSubject(subjectId);
        accessService.requireAccess(user, subject);

        UserCourseProgress progress = accessService.enroll(user, subject);
        int maxStep = Math.max(lessonRepository.findMaxStepOrder(subjectId), 1);
        int current = progress.getCurrentStepOrder() == null ? 1 : progress.getCurrentStepOrder();
        int next = Math.min(Math.min(requestedStep, current + 1), maxStep);
        if (next > current) {
            progress.setCurrentStepOrder(next);
        }
        activityService.recordToday(user);
        return toResponse(progress);
    }

    /** Урок отмечен как пройденный — открывается следующий. */
    @Transactional
    public LessonCompleteResponse completeLesson(User user, Long lessonId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new NotFoundException("Урок не найден"));
        Subject subject = lesson.getSubject();
        accessService.requireAccess(user, subject);

        UserCourseProgress progress = accessService.enroll(user, subject);
        int maxStep = lessonRepository.findMaxStepOrder(subject.getId());
        if (lesson.getStepOrder().equals(progress.getCurrentStepOrder()) && progress.getCurrentStepOrder() < maxStep) {
            progress.setCurrentStepOrder(progress.getCurrentStepOrder() + 1);
        }
        boolean finished = lesson.getStepOrder() >= maxStep;
        activityService.recordToday(user);
        return new LessonCompleteResponse(progress.getCurrentStepOrder(), finished);
    }

    private ProgressResponse toResponse(UserCourseProgress progress) {
        int max = properties.getQuiz().getMaxAttempts();
        return ProgressResponse.builder()
                .currentStepOrder(progress.getCurrentStepOrder() == null ? 1 : progress.getCurrentStepOrder())
                .completed(progress.isCompleted())
                .lastScore(progress.getLastScore() == null ? 0 : progress.getLastScore())
                .attemptsCount(progress.getAttemptsCount() == null ? 0 : progress.getAttemptsCount())
                .attemptsLeft(progress.attemptsLeft(max))
                .quizLocked(progress.isQuizLocked(max))
                .build();
    }
}
