package com.centernit.webportal.service;

import com.centernit.webportal.common.CourseRules;
import com.centernit.webportal.repository.CourseScheduleItemRepository;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.admin.AdminLessonDTO;
import com.centernit.webportal.dto.admin.CreateSubjectRequest;
import com.centernit.webportal.dto.admin.LessonTranslationRequest;
import com.centernit.webportal.dto.admin.SubjectConstructorDTO;
import com.centernit.webportal.dto.admin.TranslationRequest;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Lesson;
import com.centernit.webportal.model.LessonTranslation;
import com.centernit.webportal.model.LessonVideo;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.SubjectTranslation;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.LessonRepository;
import com.centernit.webportal.repository.LessonTranslationRepository;
import com.centernit.webportal.repository.LessonVideoRepository;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.SubjectTranslationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Конструктор курсов: курсы, переводы, уроки, видео, цены. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminCourseService {

    private final SubjectRepository subjectRepository;
    private final CourseScheduleItemRepository scheduleRepository;
    private final SubjectTranslationRepository subjectTranslationRepository;
    private final LessonRepository lessonRepository;
    private final LessonTranslationRepository lessonTranslationRepository;
    private final LessonVideoRepository lessonVideoRepository;
    private final FileStorageService fileStorage;
    private final AppProperties properties;

    // ------------------------------------------------------------------ курсы

    @Transactional(readOnly = true)
    public List<SubjectConstructorDTO> getSubjects() {
        List<Subject> subjects = subjectRepository.findAllByOrderByProgramCodeAscIdAsc();
        List<Long> ids = subjects.stream().map(Subject::getId).collect(Collectors.toList());
        Map<Long, Set<String>> languagesBySubject = ids.isEmpty() ? Map.of()
                : subjectTranslationRepository.findBySubjectIdIn(ids).stream()
                .collect(Collectors.groupingBy(
                        t -> t.getSubject().getId(),
                        Collectors.mapping(t -> Language.from(t.getLanguage()).code(), Collectors.toSet())));

        return subjects.stream()
                .map(subject -> toDto(subject, languagesBySubject.getOrDefault(subject.getId(), Set.of())))
                .collect(Collectors.toList());
    }

    @Transactional
    public SubjectConstructorDTO createSubject(CreateSubjectRequest request, User author) {
        Language language = Language.parseStrict(request.getLanguage());
        String title = request.getTitle().trim();
        if (subjectRepository.existsByTitle(title)) {
            throw new ConflictException("Курс с таким названием уже существует");
        }

        Subject subject = new Subject();
        subject.setProgramCode(request.getProgramCode().trim());
        subject.setLanguage(language.code());
        subject.setTitle(title);
        subject.setDescription(request.getDescription());
        subject.setHours(request.getHours());
        subject.setPrice(normalizePrice(request.getPrice()));
        CourseRules.requireMinHours(subject.getHours(), subject.isFree());
        subject.setCreatedBy(author);
        Subject saved = subjectRepository.save(subject);

        upsertSubjectTranslation(saved, language, title, request.getDescription());
        log.info("Subject created: id={}, by user={}", saved.getId(), author.getId());
        return toDto(saved, Set.of(language.code()));
    }

    @Transactional
    public void updatePrice(Long subjectId, BigDecimal price) {
        Subject subject = getSubject(subjectId);
        subject.setPrice(normalizePrice(price));
        CourseRules.requireMinHours(subject.getHours(), subject.isFree());
        log.info("Subject price changed: id={}, price={}", subjectId, subject.getPrice());
    }

    /** Показать/скрыть курс в каталоге. Уже купившие доступ не теряют. */
    @Transactional
    public void setHidden(Long subjectId, boolean hidden) {
        Subject subject = getSubject(subjectId);
        subject.setHidden(hidden);
        log.info("Subject visibility changed: id={}, hidden={}", subjectId, hidden);
    }

    @Transactional
    public void addSubjectTranslation(Long subjectId, TranslationRequest request) {
        Subject subject = getSubject(subjectId);
        Language language = Language.parseStrict(request.getLanguage());
        SubjectTranslation translation = upsertSubjectTranslation(subject, language, request.getTitle().trim(), request.getDescription());
        if (request.getObjectives() != null) {
            translation.setObjectives(request.getObjectives().isBlank() ? null : request.getObjectives().trim());
        }
    }

    @Transactional
    public String deleteSubject(Long subjectId) {
        Subject subject = getSubject(subjectId);
        String title = subject.getTitle();
        scheduleRepository.deleteBySubjectId(subjectId);
        subjectRepository.delete(subject);
        log.info("Subject deleted: id={}", subjectId);
        return title;
    }

    // ------------------------------------------------------------------ уроки

    @Transactional(readOnly = true)
    public List<AdminLessonDTO> getLessons(Long subjectId) {
        List<Lesson> lessons = lessonRepository.findBySubjectIdOrderByStepOrderAsc(subjectId);
        List<Long> ids = lessons.stream().map(Lesson::getId).collect(Collectors.toList());
        Set<Long> withVideo = ids.isEmpty() ? Set.of() : new HashSet<>(lessonVideoRepository.findLessonIdsWithVideo(ids));
        return lessons.stream()
                .map(l -> new AdminLessonDTO(l.getId(), l.getStepOrder(), l.getTitle(), withVideo.contains(l.getId())))
                .collect(Collectors.toList());
    }

    /** Новый урок получает следующий порядковый номер; видео — опционально. */
    @Transactional
    public Long createLesson(Long subjectId, String languageRaw, String title, String textMaterial, MultipartFile video) {
        Subject subject = getSubject(subjectId);
        if (!StringUtils.hasText(title)) {
            throw new BadRequestException("Укажите название урока");
        }
        Language language = StringUtils.hasText(languageRaw)
                ? Language.parseStrict(languageRaw)
                : Language.from(subject.getLanguage());

        Lesson lesson = new Lesson();
        lesson.setSubject(subject);
        lesson.setTitle(title.trim());
        lesson.setTextMaterial(textMaterial);
        lesson.setStepOrder(lessonRepository.findMaxStepOrder(subjectId) + 1);
        Lesson saved = lessonRepository.save(lesson);

        LessonTranslation translation = new LessonTranslation();
        translation.setLesson(saved);
        translation.setLanguage(language.code());
        translation.setTitle(saved.getTitle());
        translation.setTextMaterial(textMaterial);
        lessonTranslationRepository.save(translation);

        if (video != null && !video.isEmpty()) {
            attachVideo(saved, video);
        }
        log.info("Lesson created: id={}, subject={}, step={}", saved.getId(), subjectId, saved.getStepOrder());
        return saved.getId();
    }

    @Transactional
    public void addLessonTranslation(Long lessonId, LessonTranslationRequest request) {
        Lesson lesson = getLesson(lessonId);
        Language language = Language.parseStrict(request.getLanguage());
        LessonTranslation translation = lessonTranslationRepository
                .findByLessonIdAndLanguageIgnoreCase(lessonId, language.code())
                .orElseGet(LessonTranslation::new);
        translation.setLesson(lesson);
        translation.setLanguage(language.code());
        translation.setTitle(request.getTitle().trim());
        translation.setTextMaterial(request.getTextMaterial());
        lessonTranslationRepository.save(translation);
    }

    @Transactional
    public void uploadVideo(Long lessonId, MultipartFile video) {
        attachVideo(getLesson(lessonId), video);
    }

    @Transactional
    public void deleteLesson(Long lessonId) {
        Lesson lesson = getLesson(lessonId);
        lessonVideoRepository.findByLessonId(lessonId).ifPresent(video -> {
            lessonVideoRepository.delete(video);
            fileStorage.deleteQuietly(video.getFilePath());
        });
        lessonTranslationRepository.deleteByLessonId(lessonId);
        lessonRepository.delete(lesson);
        log.info("Lesson deleted: id={}", lessonId);
    }

    // ------------------------------------------------------------------ helpers

    private void attachVideo(Lesson lesson, MultipartFile file) {
        Path stored = fileStorage.store(file, properties.getStorage().getVideoDir(),
                FileStorageService.VIDEO_EXTENSIONS, "video/");

        LessonVideo video = lessonVideoRepository.findByLessonId(lesson.getId()).orElseGet(LessonVideo::new);
        String previousPath = video.getFilePath();

        video.setLesson(lesson);
        video.setFileName(stored.getFileName().toString());
        video.setContentType(file.getContentType() != null ? file.getContentType() : "video/mp4");
        video.setFilePath(stored.toString());
        lessonVideoRepository.save(video);

        if (previousPath != null && !previousPath.equals(video.getFilePath())) {
            fileStorage.deleteQuietly(previousPath);
        }
    }

    private SubjectTranslation upsertSubjectTranslation(Subject subject, Language language, String title, String description) {
        SubjectTranslation translation = subjectTranslationRepository
                .findBySubjectIdAndLanguageIgnoreCase(subject.getId(), language.code())
                .orElseGet(SubjectTranslation::new);
        translation.setSubject(subject);
        translation.setLanguage(language.code());
        translation.setTitle(title);
        translation.setDescription(description);
        return subjectTranslationRepository.save(translation);
    }

    private SubjectConstructorDTO toDto(Subject subject, Set<String> translationLanguages) {
        Set<String> languages = new HashSet<>(translationLanguages);
        String mainLanguage = Language.from(subject.getLanguage()).code();
        languages.add(mainLanguage);
        return SubjectConstructorDTO.builder()
                .id(subject.getId())
                .programCode(subject.getProgramCode())
                .language(mainLanguage)
                .title(subject.getTitle())
                .description(subject.getDescription())
                .hours(subject.getHours())
                .price(subject.getPrice())
                .hasRu(languages.contains(Language.RU.code()))
                .hasKz(languages.contains(Language.KZ.code()))
                .hidden(subject.isHiddenFromCatalog())
                .build();
    }

    private Subject getSubject(Long subjectId) {
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new NotFoundException("Курс не найден"));
    }

    private Lesson getLesson(Long lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new NotFoundException("Урок не найден"));
    }

    private static BigDecimal normalizePrice(BigDecimal price) {
        return price == null || price.signum() <= 0 ? null : price;
    }
}
