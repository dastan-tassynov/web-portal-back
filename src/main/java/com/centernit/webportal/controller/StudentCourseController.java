package com.centernit.webportal.controller;

import com.centernit.webportal.dto.SubjectGroupDTO;
import com.centernit.webportal.dto.SubjectShortDTO;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/student/courses")
//@CrossOrigin(origins = "http://localhost:4200")
public class StudentCourseController {
    private final SubjectRepository subjectRepository;
    private final LessonRepository lessonRepository;
    private final UserRepository userRepository;
    private final UserCourseProgressRepository progressRepository;
    private final SubjectTranslationRepository subjectTranslationRepository;
    private final LessonTranslationRepository lessonTranslationRepository;

    public StudentCourseController(SubjectRepository subjectRepository,
                                   LessonRepository lessonRepository,
                                   UserRepository userRepository,
                                   UserCourseProgressRepository progressRepository, SubjectTranslationRepository subjectTranslationRepository, LessonTranslationRepository lessonTranslationRepository) {
        this.subjectRepository = subjectRepository;
        this.lessonRepository = lessonRepository;
        this.userRepository = userRepository;
        this.progressRepository = progressRepository;
        this.subjectTranslationRepository = subjectTranslationRepository;
        this.lessonTranslationRepository = lessonTranslationRepository;
    }

//    @GetMapping
//    public ResponseEntity<?> getAllCoursesDefault(@AuthenticationPrincipal UserDetails userDetails) {
//        // Просто перенаправляем вызов на уже готовый рабочий метод ниже
//        return getAllSubjectsWithProgress(userDetails);
//    }

    // 1. ПОЛУЧИТЬ ПРЕДМЕТЫ (ВСЕ ИЛИ ТОЛЬКО КУПЛЕННЫЕ)
    // Маршрут: GET /api/student/courses/subjects?purchasedOnly=true (или false)
    @GetMapping("/subjects")
    public ResponseEntity<?> getAllSubjectsWithProgress(
            java.security.Principal principal,
            @RequestParam(value = "purchasedOnly", defaultValue = "false") boolean purchasedOnly,
            @RequestParam(value = "lang", defaultValue = "ru") String lang) {

        if (principal == null) {
            return ResponseEntity.status(401).body("Пользователь не авторизован");
        }

        // ИСПРАВЛЕНО: Безопасно берем username без NullPointerException
        String username = principal.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        List<Subject> subjects = subjectRepository.findByLanguage(lang);

        List<Map<String, Object>> response = subjects.stream().map(subject -> {
                    Map<String, Object> dto = new HashMap<>();
                    dto.put("id", subject.getId());
                    SubjectTranslation translation =
                            subjectTranslationRepository
                                    .findBySubjectIdAndLanguage(subject.getId(), lang)
                                    .orElse(null);

                    if (translation != null) {

                        dto.put("title", translation.getTitle());
                        dto.put("description", translation.getDescription());

                    } else {

                        dto.put("title", subject.getTitle());
                        dto.put("description", subject.getDescription());

                    }

                    Optional<UserCourseProgress> progressOpt = progressRepository.findByUserIdAndSubjectId(user.getId(), subject.getId());

                    if (progressOpt.isPresent()) {
                        UserCourseProgress progress = progressOpt.get();
                        dto.put("isCompleted", progress.isCompleted());
                        dto.put("lastScore", progress.getLastScore());
                        dto.put("attemptsCount", progress.getAttemptsCount());
                        dto.put("hasAccess", true); // Студент уже учится на нем
                    } else {
                        dto.put("isCompleted", false);
                        dto.put("lastScore", null);
                        dto.put("attemptsCount", 0);
                        dto.put("hasAccess", false); // Новый курс, еще не куплен/не начат
                    }
                    return dto;
                })
                // ВОТ ЗДЕСЬ ФИЛЬТРУЕМ: если фронт просит только купленные, убираем те, где hasAccess == false
                .filter(dto -> !purchasedOnly || (boolean) dto.get("hasAccess"))
                .collect(Collectors.toList());
        Map<String, List<Map<String,Object>>> grouped =
                response.stream()
                        .collect(Collectors.groupingBy(
                                dto -> (String) dto.get("programCode")
                        ));
        return ResponseEntity.ok(response);
    }

    // 2. ПОЛУЧИТЬ СПИСОК УРОКОВ ПРЕДМЕТА, ОТСОРТИРОВАННЫХ ПО ПОРЯДКУ (step_order)
    // Маршрут: GET /api/student/courses/subjects/{subjectId}/lessons
    @GetMapping("/subjects/{subjectId}/lessons")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getLessonsBySubject(
            @PathVariable Long subjectId,
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(value = "lang", defaultValue = "ru") String lang) {

        // 1. Ищем предмет
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Предмет не найден"));

        // 2. Ищем уроки
        List<Lesson> lessons = lessonRepository.findBySubjectIdOrderByStepOrderAsc(subjectId);

        // 3. Формируем ответ, который содержит и описание курса, и список уроков
        Map<String, Object> response = new HashMap<>();

        // Данные курса (subject)
        response.put("subjectTitle", subject.getTitle());
        response.put("subjectDescription", subject.getDescription());

        // Список уроков
        List<Map<String, Object>> lessonsList = lessons.stream().map(lesson -> {
            Map<String, Object> dto = new HashMap<>();
            dto.put("id", lesson.getId());
            dto.put("stepOrder", lesson.getStepOrder());
            LessonTranslation translation =
                    lessonTranslationRepository
                            .findByLessonIdAndLanguage(lesson.getId(), lang)
                            .orElse(null);

            if (translation != null) {

                dto.put("title", translation.getTitle());
                dto.put("textMaterial", translation.getTextMaterial());

            } else {

                dto.put("title", lesson.getTitle());
                dto.put("textMaterial", lesson.getTextMaterial());

            }
            return dto;
        }).collect(Collectors.toList());

        response.put("lessons", lessonsList);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/lessons/{lessonId}/complete")
    @Transactional
    public ResponseEntity<?> completeLesson(
            @PathVariable Long lessonId,
            @AuthenticationPrincipal UserDetails userDetails) {

        // 1. Ищем пользователя и текущий урок
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        Lesson currentLesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new RuntimeException("Урок не найден"));

        Long subjectId = currentLesson.getSubject().getId();

        // 2. Ищем или создаем запись прогресса по курсу (используем правильные переменные)
        UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                .orElseGet(() -> {
                    UserCourseProgress newProgress = new UserCourseProgress();
                    newProgress.setUser(user); // Передаем объект целиком, Hibernate сам свяжет ID
                    newProgress.setSubject(currentLesson.getSubject());
                    newProgress.setCompleted(false);
                    newProgress.setAttemptsCount(0);
                    newProgress.setCurrentStepOrder(1); // Изначально доступен 1-й урок
                    return progressRepository.save(newProgress);
                });

        // 3. Логика продвижения: увеличиваем шаг, только если студент прошел именно тот урок,
        // на котором сейчас застопорился его прогресс.
        // (Это защитит от багов, если он решит перечитать Урок 1, уже находясь на Уроке 5)
        if (currentLesson.getStepOrder().equals(progress.getCurrentStepOrder())) {
            progress.setCurrentStepOrder(progress.getCurrentStepOrder() + 1);
            progressRepository.save(progress); // Фиксируем новый шаг в БД
        }

        // 4. Проверяем, был ли этот урок последним в курсе
        List<Lesson> allLessons = lessonRepository.findBySubjectIdOrderByStepOrderAsc(subjectId);
        boolean isLastLesson = currentLesson.getStepOrder() >= allLessons.size();

        // 5. Возвращаем фронту всю нужную информацию для красивого редиректа
        return ResponseEntity.ok(Map.of(
                "message", "Урок " + currentLesson.getStepOrder() + " успешно пройден!",
                "currentStepOrder", progress.getCurrentStepOrder(),
                "isCourseLessonsFinished", isLastLesson // Если true, Angular откроет кнопку "Пройти тест"
        ));
    }

    @GetMapping("/dashboard-groups")
    public ResponseEntity<?> getDashboardGroups(
            Principal principal,
            @RequestParam(value = "purchasedOnly", defaultValue = "false") boolean purchasedOnly,
            @RequestParam(value = "lang", defaultValue = "RU") String lang) {

        if (principal == null) {
            return ResponseEntity.status(401).body("Пользователь не авторизован");
        }
        System.out.println("lang = [" + lang + "]");
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
//        List<Subject> subjects = subjectRepository.findByLanguage(lang.toUpperCase());
        List<Subject> subjects = subjectRepository.findAll();

        System.out.println("ALL = " + subjects.size());

        subjects.forEach(s ->
                System.out.println(
                        s.getId() + " | " +
                                s.getLanguage() + " | " +
                                s.getTitle()
                )
        );
        System.out.println("Subjects count = " + subjects.size());
        Map<String, List<Subject>> groupedSubjects = subjects.stream()
                .collect(Collectors.groupingBy(Subject::getProgramCode));
        List<SubjectGroupDTO> result = new java.util.ArrayList<>();
        for (Map.Entry<String, List<Subject>> entry : groupedSubjects.entrySet()) {
            SubjectGroupDTO group = new SubjectGroupDTO();
            group.setProgramCode(entry.getKey());
            List<Subject> groupSubjects = entry.getValue();
            Subject firstSubject = groupSubjects.get(0);
            group.setGroupTitle(firstSubject.getProgramCode());
            List<SubjectShortDTO> courses = new java.util.ArrayList<>();
            for (Subject subject : groupSubjects) {
                SubjectShortDTO dto = new SubjectShortDTO();
                dto.setId(subject.getId());
                SubjectTranslation translation =
                        subjectTranslationRepository
                                .findBySubjectIdAndLanguage(subject.getId(), lang.toUpperCase())
                                .orElse(null);

                if (translation != null) {
                    dto.setTitle(translation.getTitle());
                    dto.setDescription(translation.getDescription());
                } else {
                    dto.setTitle(subject.getTitle());
                    dto.setDescription(subject.getDescription());
                }
                Optional<UserCourseProgress> progressOpt =
                        progressRepository.findByUserIdAndSubjectId(user.getId(), subject.getId());
                if (progressOpt.isPresent()) {
                    UserCourseProgress progress = progressOpt.get();
                    dto.setHasAccess(true);
                    dto.setCompleted(progress.isCompleted());
                    dto.setAttemptsCount(progress.getAttemptsCount());
                    dto.setLastScore(progress.getLastScore());
                } else {
                    dto.setHasAccess(false);
                    dto.setCompleted(false);
                    dto.setAttemptsCount(0);
                    dto.setLastScore(null);
                }
                if (!purchasedOnly || dto.isHasAccess()) {
                    courses.add(dto);}}
            if (!courses.isEmpty()) {
                group.setCourses(courses);
                result.add(group);}}
        return ResponseEntity.ok(result);
    }
}
