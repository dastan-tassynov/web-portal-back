package com.centernit.webportal.service;

import com.centernit.webportal.dto.admin.ScheduleItemRequest;
import com.centernit.webportal.dto.course.CourseSupportDTO;
import com.centernit.webportal.dto.course.ScheduleItemDTO;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.CourseScheduleItem;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.CourseScheduleItemRepository;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Расписание учебных занятий (п. 24.3) и посткурсовое сопровождение (п. 24.4) —
 * обязательные составляющие LMS по Правилам организации курсов повышения квалификации.
 */
@Service
@RequiredArgsConstructor
public class CourseScheduleService {

    private final CourseScheduleItemRepository scheduleRepository;
    private final SubjectRepository subjectRepository;
    private final UserCourseProgressRepository progressRepository;
    private final CourseAccessService accessService;

    // ---------------------------------------------------------------- админка

    @Transactional(readOnly = true)
    public List<ScheduleItemDTO> adminSchedule(Long subjectId) {
        getSubject(subjectId);
        return toDtos(scheduleRepository.findBySubjectIdOrderByStartsAtAsc(subjectId), true);
    }

    @Transactional
    public List<ScheduleItemDTO> replaceSchedule(Long subjectId, List<ScheduleItemRequest> items) {
        Subject subject = getSubject(subjectId);
        scheduleRepository.deleteBySubjectId(subjectId);
        items.stream()
                .sorted(Comparator.comparing(ScheduleItemRequest::getStartsAt))
                .forEach(r -> {
                    CourseScheduleItem item = new CourseScheduleItem();
                    item.setSubject(subject);
                    item.setStartsAt(r.getStartsAt());
                    item.setDurationMinutes(r.getDurationMinutes());
                    item.setType(r.getType());
                    item.setTitle(r.getTitle().trim());
                    item.setLink(StringUtils.hasText(r.getLink()) ? r.getLink().trim() : null);
                    scheduleRepository.save(item);
                });
        return adminSchedule(subjectId);
    }

    @Transactional
    public void deleteForSubject(Long subjectId) {
        scheduleRepository.deleteBySubjectId(subjectId);
    }

    // ---------------------------------------------------------------- сайт и кабинет

    /** Для публичной страницы курса: ссылки на встречи — только тем, у кого есть доступ. */
    @Transactional(readOnly = true)
    public List<ScheduleItemDTO> schedule(Long subjectId, boolean withLinks) {
        return toDtos(scheduleRepository.findBySubjectIdOrderByStartsAtAsc(subjectId), withLinks);
    }

    /** Занятия всех курсов слушателя — для календаря в кабинете. */
    @Transactional(readOnly = true)
    public List<CourseScheduleItem> forSubjects(Collection<Long> subjectIds) {
        return subjectIds.isEmpty() ? List.of() : scheduleRepository.findBySubjectIds(subjectIds);
    }

    @Transactional(readOnly = true)
    public CourseSupportDTO support(User user, Long subjectId) {
        Subject subject = getSubject(subjectId);
        accessService.requireAccess(user, subject);
        boolean hasPostCourse = StringUtils.hasText(subject.getPostCourseMaterials());
        boolean completed = user.isStaff() || progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                .map(p -> p.isCompleted()).orElse(false);
        boolean open = hasPostCourse && completed;
        return new CourseSupportDTO(
                schedule(subjectId, true),
                hasPostCourse,
                open,
                open ? subject.getPostCourseMaterials() : null);
    }

    private List<ScheduleItemDTO> toDtos(List<CourseScheduleItem> items, boolean withLinks) {
        return items.stream()
                .map(i -> new ScheduleItemDTO(i.getId(), i.getStartsAt(), i.getDurationMinutes(), i.getType(),
                        i.getTitle(), withLinks ? i.getLink() : null))
                .collect(Collectors.toList());
    }

    private Subject getSubject(Long subjectId) {
        return subjectRepository.findById(subjectId).orElseThrow(() -> new NotFoundException("Курс не найден"));
    }
}
