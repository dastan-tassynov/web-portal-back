package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.course.CourseLessonsResponse;
import com.centernit.webportal.dto.course.LessonView;
import com.centernit.webportal.dto.course.PublicCourseDTO;
import com.centernit.webportal.dto.course.SubjectGroupDTO;
import com.centernit.webportal.dto.course.SubjectShortDTO;
import com.centernit.webportal.model.Lesson;
import com.centernit.webportal.model.LessonTranslation;
import com.centernit.webportal.model.OrleuProgram;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.SubjectTranslation;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.LessonRepository;
import com.centernit.webportal.repository.LessonVideoRepository;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import com.centernit.webportal.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Каталог курсов для студента. Всё собирается фиксированным числом запросов
 * (курсы + переводы + прогресс), вместо 2 запросов на каждый курс, как было раньше.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseCatalogService {

    private static final String NO_PROGRAM = "OTHER";

    private final SubjectRepository subjectRepository;
    private final LessonRepository lessonRepository;
    private final LessonVideoRepository lessonVideoRepository;
    private final UserCourseProgressRepository progressRepository;
    private final LocalizedContentService localizedContent;
    private final CourseAccessService accessService;
    private final JwtService jwtService;
    private final OrleuProgramService orleuPrograms;

    /** Курсы, сгруппированные по программам. purchasedOnly — только курсы, на которые студент зачислен. */
    public List<SubjectGroupDTO> getDashboardGroups(User user, boolean purchasedOnly, Language language) {
        List<SubjectShortDTO> cards = buildCards(user, subjectRepository.findAllByOrderByProgramCodeAscIdAsc(),
                purchasedOnly, language);

        Map<String, List<SubjectShortDTO>> grouped = cards.stream()
                .collect(Collectors.groupingBy(
                        card -> card.getProgramCode() == null ? NO_PROGRAM : card.getProgramCode(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<SubjectGroupDTO> result = new ArrayList<>();
        grouped.forEach((programCode, courses) -> result.add(new SubjectGroupDTO(programCode, programCode, courses)));
        return result;
    }

    /** Плоский список курсов на языке пользователя (используется в личном кабинете). */
    public List<SubjectShortDTO> getSubjects(User user, boolean purchasedOnly, Language language) {
        return buildCards(user, subjectRepository.findByLanguageIgnoreCaseOrderByIdAsc(language.code()),
                purchasedOnly, language);
    }

    /** Публичный каталог: все курсы с ценами, на запрошенном языке. */
    public List<PublicCourseDTO> getPublicCatalog(Language language) {
        List<Subject> subjects = subjectRepository.findAllByOrderByProgramCodeAscIdAsc().stream()
                .filter(subject -> !subject.isHiddenFromCatalog())
                .collect(Collectors.toList());
        Map<Long, SubjectTranslation> translations = localizedContent.subjectTranslations(
                subjects.stream().map(Subject::getId).collect(Collectors.toList()), language);
        Map<String, OrleuProgram> programs = orleuPrograms.byCode();
        Map<Long, Long> lessonCounts = new java.util.HashMap<>();
        if (!subjects.isEmpty()) {
            for (Object[] row : lessonRepository.countBySubjectIds(
                    subjects.stream().map(Subject::getId).collect(Collectors.toList()))) {
                lessonCounts.put((Long) row[0], ((Number) row[1]).longValue());
            }
        }
        return subjects.stream()
                .map(subject -> {
                    SubjectTranslation t = translations.get(subject.getId());
                    OrleuProgramService.Group group = OrleuProgramService.groupOf(subject, programs, language);
                    return PublicCourseDTO.builder()
                            .id(subject.getId())
                            .title(localizedContent.subjectTitle(subject, t))
                            .description(localizedContent.subjectDescription(subject, t))
                            .programCode(subject.getProgramCode())
                            .directionId(subject.getDirection() != null ? subject.getDirection().getId() : null)
                            .directionTitle(subject.getDirection() != null
                                    ? CourseDetailsService.title(subject.getDirection(), language) : null)
                            .groupKey(group.getKey())
                            .groupTitle(group.getTitle())
                            .hours(subject.getHours())
                            .price(subject.getPrice())
                            .free(subject.isFree())
                            .lessonCount(lessonCounts.getOrDefault(subject.getId(), 0L).intValue())
                            .build();
                })
                .collect(Collectors.toList());
    }

    public CourseLessonsResponse getLessons(User user, Long subjectId, Language language) {
        Subject subject = accessService.getSubject(subjectId);
        accessService.requireAccess(user, subject);

        List<Lesson> lessons = lessonRepository.findBySubjectIdOrderByStepOrderAsc(subjectId);
        List<Long> lessonIds = lessons.stream().map(Lesson::getId).collect(Collectors.toList());
        Map<Long, LessonTranslation> translations = localizedContent.lessonTranslations(lessonIds, language);
        Set<Long> withVideo = lessonIds.isEmpty()
                ? Set.of()
                : new HashSet<>(lessonVideoRepository.findLessonIdsWithVideo(lessonIds));
        SubjectTranslation subjectTranslation = localizedContent.subjectTranslations(List.of(subjectId), language).get(subjectId);

        List<LessonView> views = lessons.stream()
                .map(lesson -> {
                    LessonTranslation t = translations.get(lesson.getId());
                    return LessonView.builder()
                            .id(lesson.getId())
                            .stepOrder(lesson.getStepOrder())
                            .title(localizedContent.lessonTitle(lesson, t))
                            .textMaterial(localizedContent.lessonText(lesson, t))
                            .videoUrl(withVideo.contains(lesson.getId()) ? videoUrl(user, lesson.getId()) : null)
                            .build();
                })
                .collect(Collectors.toList());

        return CourseLessonsResponse.builder()
                .subjectId(subjectId)
                .subjectTitle(localizedContent.subjectTitle(subject, subjectTranslation))
                .subjectDescription(localizedContent.subjectDescription(subject, subjectTranslation))
                .lessons(views)
                .build();
    }

    private String videoUrl(User user, Long lessonId) {
        return "/api/student/videos/stream/lesson/" + lessonId
                + "?token=" + jwtService.generateStreamToken(user.getUsername(), lessonId);
    }

    private List<SubjectShortDTO> buildCards(User user, List<Subject> subjects, boolean purchasedOnly, Language language) {
        if (subjects.isEmpty()) {
            return List.of();
        }
        List<Long> ids = subjects.stream().map(Subject::getId).collect(Collectors.toList());
        Map<Long, SubjectTranslation> translations = localizedContent.subjectTranslations(ids, language);
        Map<Long, UserCourseProgress> progressBySubject = progressRepository.findByUserId(user.getId()).stream()
                .collect(Collectors.toMap(p -> p.getSubject().getId(), Function.identity(), (a, b) -> a));

        List<SubjectShortDTO> cards = new ArrayList<>();
        for (Subject subject : subjects) {
            UserCourseProgress progress = progressBySubject.get(subject.getId());
            boolean enrolled = progress != null;
            if (purchasedOnly && !enrolled) {
                continue;
            }
            SubjectTranslation t = translations.get(subject.getId());
            cards.add(SubjectShortDTO.builder()
                    .id(subject.getId())
                    .title(localizedContent.subjectTitle(subject, t))
                    .description(localizedContent.subjectDescription(subject, t))
                    .programCode(subject.getProgramCode())
                    .hours(subject.getHours())
                    .price(subject.getPrice())
                    .free(subject.isFree())
                    .hasAccess(enrolled || subject.isFree() || user.isStaff())
                    .completed(enrolled && progress.isCompleted())
                    .attemptsCount(enrolled ? nullToZero(progress.getAttemptsCount()) : 0)
                    .lastScore(enrolled ? progress.getLastScore() : null)
                    .build());
        }
        return cards;
    }

    private static int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }
}
