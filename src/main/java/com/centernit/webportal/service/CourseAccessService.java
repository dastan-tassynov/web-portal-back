package com.centernit.webportal.service;

import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

/**
 * Единое правило доступа к содержимому курса (уроки, видео, тест, сертификат).
 * <p>
 * Доступ есть, если:
 * <ul>
 *     <li>пользователь — администратор, или</li>
 *     <li>курс бесплатный (цена не задана или 0), или</li>
 *     <li>пользователь зачислен на курс (есть запись прогресса). Запись создаётся после оплаты,
 *     а у старых студентов она уже есть — они доступ не теряют.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class CourseAccessService {

    private final SubjectRepository subjectRepository;
    private final UserCourseProgressRepository progressRepository;

    public Subject getSubject(Long subjectId) {
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new NotFoundException("Курс не найден"));
    }

    public boolean hasAccess(User user, Subject subject) {
        return user.isStaff()
                || subject.isFree()
                || progressRepository.existsByUserIdAndSubjectId(user.getId(), subject.getId());
    }

    /** 402 Payment Required — фронтенд по этому статусу предлагает оплатить курс. */
    public void requireAccess(User user, Subject subject) {
        if (!hasAccess(user, subject)) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "Курс не оплачен");
        }
    }

    /** Возвращает запись прогресса, создавая её при первом обращении (зачисление на курс). */
    @Transactional
    public UserCourseProgress enroll(User user, Subject subject) {
        return progressRepository.findByUserIdAndSubjectId(user.getId(), subject.getId())
                .orElseGet(() -> {
                    UserCourseProgress progress = new UserCourseProgress();
                    progress.setUser(user);
                    progress.setSubject(subject);
                    progress.setCompleted(false);
                    progress.setAttemptsCount(0);
                    progress.setCurrentStepOrder(1);
                    progress.setEnrolledAt(LocalDateTime.now());
                    return progressRepository.save(progress);
                });
    }
}
