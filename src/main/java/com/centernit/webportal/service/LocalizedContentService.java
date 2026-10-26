package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.model.Lesson;
import com.centernit.webportal.model.LessonTranslation;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.SubjectTranslation;
import com.centernit.webportal.repository.LessonTranslationRepository;
import com.centernit.webportal.repository.SubjectTranslationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Выбор текста на нужном языке с откатом на основной язык курса.
 * Все переводы грузятся одним запросом на список (без N+1).
 */
@Service
@RequiredArgsConstructor
public class LocalizedContentService {

    private final SubjectTranslationRepository subjectTranslationRepository;
    private final LessonTranslationRepository lessonTranslationRepository;

    public Map<Long, SubjectTranslation> subjectTranslations(Collection<Long> subjectIds, Language language) {
        if (subjectIds.isEmpty()) {
            return Map.of();
        }
        return subjectTranslationRepository.findBySubjectIdInAndLanguageIgnoreCase(subjectIds, language.code())
                .stream()
                .collect(Collectors.toMap(t -> t.getSubject().getId(), Function.identity(), (a, b) -> a));
    }

    public Map<Long, LessonTranslation> lessonTranslations(Collection<Long> lessonIds, Language language) {
        if (lessonIds.isEmpty()) {
            return Map.of();
        }
        return lessonTranslationRepository.findByLessonIdInAndLanguageIgnoreCase(lessonIds, language.code())
                .stream()
                .collect(Collectors.toMap(t -> t.getLesson().getId(), Function.identity(), (a, b) -> a));
    }

    public String subjectTitle(Subject subject, SubjectTranslation translation) {
        return translation != null && notBlank(translation.getTitle()) ? translation.getTitle() : subject.getTitle();
    }

    public String subjectDescription(Subject subject, SubjectTranslation translation) {
        return translation != null && notBlank(translation.getDescription())
                ? translation.getDescription() : subject.getDescription();
    }

    public String lessonTitle(Lesson lesson, LessonTranslation translation) {
        return translation != null && notBlank(translation.getTitle()) ? translation.getTitle() : lesson.getTitle();
    }

    public String lessonText(Lesson lesson, LessonTranslation translation) {
        return translation != null && notBlank(translation.getTextMaterial())
                ? translation.getTextMaterial() : lesson.getTextMaterial();
    }

    /** Название курса на нужном языке (одиночный запрос — для сертификатов, заказов и т.п.). */
    public String subjectTitle(Subject subject, Language language) {
        return subjectTranslationRepository.findBySubjectIdAndLanguageIgnoreCase(subject.getId(), language.code())
                .map(t -> subjectTitle(subject, t))
                .orElse(subject.getTitle());
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
