package com.centernit.webportal.controller;

import com.centernit.webportal.dto.*;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/courses")
// Доступ разрешен только Администраторам и Супер-Администраторам (в соответствии с твоим Enum Role)
@PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_SUPERADMIN')")
//@CrossOrigin(origins = "http://localhost:4200")
public class AdminCourseManagementController {
    private final SubjectRepository subjectRepository;
    private final LessonRepository lessonRepository;
    private final UserRepository userRepository;
    private final LessonVideoRepository lessonVideoRepository;
    private final SubjectTranslationRepository subjectTranslationRepository;
    private final LessonTranslationRepository lessonTranslationRepository;

    @Value("${storage.video-path}")
    private String uploadDir;

    public AdminCourseManagementController(SubjectRepository subjectRepository,
                                           LessonRepository lessonRepository,
                                           UserRepository userRepository,
                                           LessonVideoRepository lessonVideoRepository, SubjectTranslationRepository subjectTranslationRepository, LessonTranslationRepository lessonTranslationRepository, QuizQuestionTranslationRepository questionTranslationRepository, QuizAnswerTranslationRepository answerTranslationRepository) {
        this.subjectRepository = subjectRepository;
        this.lessonRepository = lessonRepository;
        this.userRepository = userRepository;
        this.lessonVideoRepository = lessonVideoRepository;
        this.subjectTranslationRepository = subjectTranslationRepository;
        this.lessonTranslationRepository = lessonTranslationRepository;
    }

    // ==========================================
    // УПРАВЛЕНИЕ ПРЕДМЕТАМИ (SUBJECTS)
    // ==========================================

    // 1. Создать новый предмет (курс) — оболочку для уроков
//    @PostMapping("/subjects")
//    @Transactional
//    public ResponseEntity<?> createSubject(@RequestBody Subject subject, java.security.Principal principal) {
//        if (principal != null) {
//            User currentUser = userRepository.findByUsername(principal.getName()).orElse(null);
//            subject.setCreatedBy(currentUser);
//        }
//        Subject savedSubject = subjectRepository.save(subject);
//        return ResponseEntity.ok(savedSubject);
//    }
    @GetMapping("/subjects")
    public ResponseEntity<List<SubjectConstructorDTO>> getSubjectsForConstructor() {

        List<Subject> subjects = subjectRepository.findAll();
        List<SubjectConstructorDTO> result = new ArrayList<>();
        for (Subject subject : subjects) {
//            if (lessonTranslationRepository.existsByLessonIdAndLanguage(lessonId, dto.getLanguage())) {
//                throw new RuntimeException("Перевод уже существует");
//            }
            SubjectConstructorDTO dto = new SubjectConstructorDTO();
            dto.setId(subject.getId());
            dto.setProgramCode(subject.getProgramCode());
            dto.setLanguage(subject.getLanguage());
            dto.setTitle(subject.getTitle());
            dto.setDescription(subject.getDescription());
            List<SubjectTranslation> translations =
                    subjectTranslationRepository.findBySubjectId(subject.getId());
            dto.setHasRu(
                    translations.stream()
                            .anyMatch(t -> "RU".equalsIgnoreCase(t.getLanguage()))
            );
            dto.setHasKz(
                    translations.stream()
                            .anyMatch(t -> "KZ".equalsIgnoreCase(t.getLanguage()))
            );
            result.add(dto);}
        return ResponseEntity.ok(result);
    }
    @PostMapping("/subjects")
    @Transactional
    public ResponseEntity<?> createSubject(
            @RequestBody CreateSubjectDTO dto,
            java.security.Principal principal) {
        User currentUser = null;
        if(principal != null){
            currentUser = userRepository
                    .findByUsername(principal.getName())
                    .orElse(null);
        }
        Subject subject = new Subject();
        subject.setProgramCode(dto.getProgramCode());
        subject.setLanguage(dto.getLanguage());
        subject.setTitle(dto.getTitle());
        subject.setDescription(dto.getDescription());
        subject.setHours(dto.getHours());
        subject.setCreatedBy(currentUser);
        Subject savedSubject = subjectRepository.save(subject);
        SubjectTranslation translation = new SubjectTranslation();
        translation.setSubject(savedSubject);
        translation.setLanguage(dto.getLanguage());
        translation.setTitle(dto.getTitle());
        translation.setDescription(dto.getDescription());
        subjectTranslationRepository.save(translation);
        return ResponseEntity.ok(savedSubject);
    }

    @PostMapping("/subjects/{subjectId}/translation")
    @Transactional
    public ResponseEntity<?> addSubjectTranslation(
            @PathVariable Long subjectId,
            @RequestBody CreateSubjectTranslationDTO dto) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() ->
                        new RuntimeException("Курс не найден"));

        // Проверяем, есть ли уже перевод для этого языка
        SubjectTranslation existing =
                subjectTranslationRepository
                        .findByLanguageAndSubjectId(dto.getLanguage(),subjectId);

        if (existing != null) {
            existing.setTitle(dto.getTitle());
            existing.setDescription(dto.getDescription());

            SubjectTranslation updated =
                    subjectTranslationRepository.save(existing);

            return ResponseEntity.ok(updated);
        }

        // Если перевода нет — создаем новый
        SubjectTranslation translation = new SubjectTranslation();

        translation.setSubject(subject);
        translation.setLanguage(dto.getLanguage());
        translation.setTitle(dto.getTitle());
        translation.setDescription(dto.getDescription());

        SubjectTranslation saved =
                subjectTranslationRepository.save(translation);

        return ResponseEntity.ok(saved);
    }

    // 2. Удалить предмет со всеми его уроками
    @DeleteMapping("/subjects/{subjectId}")
    @Transactional
    public ResponseEntity<?> deleteSubject(@PathVariable Long subjectId) {
        return subjectRepository.findById(subjectId)
                .map(subject -> {
                    subjectRepository.delete(subject);
                    return ResponseEntity.ok(Map.of("message", "Предмет '" + subject.getTitle() + "' успешно удален из системы."));
                })
                .orElseGet(() -> ResponseEntity.status(404).body(Map.of("message", "Предмет не найден")));
    }

    // ==========================================
    // УПРАВЛЕНИЕ УРОКАМИ (LESSONS)
    // ==========================================

    // 3. Создать новый урок с АВТОМАТИЧЕСКИМ расчетом stepOrder и опциональной загрузкой видеофайла
    // Маршрут изменен на MultipartFormData, чтобы админ мог отправить всё за ОДИН клик
    @PostMapping("/subjects/{subjectId}/lessons-multi")
    @Transactional
    public ResponseEntity<?> createLessonWithAutoStep(
            @PathVariable Long subjectId,
            @RequestParam("language") String language,
            @RequestParam("title") String title,
            @RequestParam("textMaterial") String textMaterial,
            @RequestParam(value = "videoFile", required = false) MultipartFile videoFile) {

        return subjectRepository.findById(subjectId).map(subject -> {
            try {
                Lesson lesson = new Lesson();
                lesson.setTitle(title);
                lesson.setStepOrder(lessonRepository.findBySubjectIdOrderByStepOrderAsc(subjectId).size() + 1);
                lesson.setTextMaterial(textMaterial);
                lesson.setSubject(subject);
                Lesson savedLesson = lessonRepository.save(lesson);

                LessonTranslation translation = new LessonTranslation();

                translation.setLesson(savedLesson);
                translation.setLanguage(language);
                translation.setTitle(title);
                translation.setTextMaterial(textMaterial);

                lessonTranslationRepository.save(translation);

                if (videoFile != null && !videoFile.isEmpty()) {
                    // Создаем уникальное имя
                    String fileName = System.currentTimeMillis() + "_" + videoFile.getOriginalFilename();
                    Path targetLocation = Paths.get(uploadDir).resolve(fileName);

                    // Создаем директорию, если нет
                    Files.createDirectories(targetLocation.getParent());

                    // Сохраняем файл физически
                    Files.copy(videoFile.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

                    LessonVideo video = new LessonVideo();
                    video.setFileName(videoFile.getOriginalFilename());
                    video.setContentType(videoFile.getContentType() != null ? videoFile.getContentType() : "video/mp4");
                    video.setFilePath(targetLocation.toString()); // Сохраняем ПУТЬ
                    video.setLesson(savedLesson);
                    lessonVideoRepository.save(video);
                }
                return ResponseEntity.ok(Map.of("id", savedLesson.getId(), "message", "Урок создан"));
            } catch (Exception e) {
                throw new RuntimeException("Ошибка сохранения: " + e.getMessage());
            }
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/lessons/{lessonId}/translation")
    @Transactional
    public ResponseEntity<?> addLessonTranslation(
            @PathVariable Long lessonId,
            @RequestBody CreateLessonTranslationDTO dto
    ) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() ->
                        new RuntimeException("Урок не найден"));
        // проверка
        if (lessonTranslationRepository.existsByLessonIdAndLanguage(
                lessonId,
                dto.getLanguage())) {
            throw new RuntimeException("Перевод уже существует");}
        LessonTranslation translation = new LessonTranslation();
        translation.setLesson(lesson);
        translation.setLanguage(dto.getLanguage());
        translation.setTitle(dto.getTitle());
        translation.setTextMaterial(dto.getTextMaterial());
        return ResponseEntity.ok(lessonTranslationRepository.save(translation));
    }

    @GetMapping("/subjects/{subjectId}/lessons")
    public ResponseEntity<List<LessonDTO>> getLessons(
            @PathVariable Long subjectId) {
        List<Lesson> lessons =
                lessonRepository.findBySubjectIdOrderByStepOrderAsc(subjectId);
        List<LessonDTO> result = new ArrayList<>();
        for (Lesson lesson : lessons) {
            LessonDTO dto = new LessonDTO();
            dto.setId(lesson.getId());
            dto.setTitle(lesson.getTitle());
            result.add(dto);}
        return ResponseEntity.ok(result);
    }
    // 4. Оставляем старый метод точечного добавления/обновления видео для гибкости
    @PostMapping("/lessons/{lessonId}/video")
    @Transactional
    public ResponseEntity<?> uploadVideoToLesson(@PathVariable Long lessonId, @RequestParam("videoFile") MultipartFile videoFile) {
        try {
            Lesson lesson = lessonRepository.findById(lessonId)
                    .orElseThrow(() -> new RuntimeException("Урок не найден"));

            if (videoFile != null && !videoFile.isEmpty()) {
                // 1. Находим существующее видео или создаем новое
                LessonVideo video = lessonVideoRepository.findByLessonId(lessonId)
                        .orElse(new LessonVideo());

                // 2. Если файл уже был (есть filePath), удаляем старый с диска
                if (video.getFilePath() != null) {
                    Files.deleteIfExists(Paths.get(video.getFilePath()));
                }

                // 3. Сохраняем новый файл на диск
                String fileName = System.currentTimeMillis() + "_" + videoFile.getOriginalFilename();
                Path targetLocation = Paths.get(uploadDir).resolve(fileName);
                Files.createDirectories(targetLocation.getParent());
                Files.copy(videoFile.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

                // 4. Обновляем метаданные в БД
                video.setFileName(videoFile.getOriginalFilename());
                video.setContentType(videoFile.getContentType() != null ? videoFile.getContentType() : "video/mp4");
                video.setFilePath(targetLocation.toString()); // Сохраняем только ПУТЬ
                video.setLesson(lesson);

                lessonVideoRepository.save(video);
            }
            return ResponseEntity.ok(Map.of("message", "Видео успешно прикреплено к уроку!"));
        } catch (Exception e) {
            // Пробрасываем исключение, чтобы транзакция знала об ошибке,
            // или возвращаем 500 статус
            return ResponseEntity.status(500).body(Map.of("error", "Ошибка при сохранении видео: " + e.getMessage()));
        }
    }

    // 5. Удалить конкретный урок
    @DeleteMapping("/lessons/{lessonId}")
    @Transactional
    public ResponseEntity<?> deleteLesson(@PathVariable Long lessonId) {
        if (!lessonRepository.existsById(lessonId)) {
            return ResponseEntity.status(404).body(Map.of("message", "Урок не найден"));
        }
        lessonRepository.deleteById(lessonId);
        return ResponseEntity.ok(Map.of("message", "Урок успешно удален"));
    }
}
