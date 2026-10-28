package com.centernit.webportal.controller;

import com.centernit.webportal.dto.admin.AdminLessonDTO;
import com.centernit.webportal.dto.admin.CreateQuizQuestionRequest;
import com.centernit.webportal.dto.admin.CreateSubjectRequest;
import com.centernit.webportal.dto.admin.LessonTranslationRequest;
import com.centernit.webportal.dto.admin.SubjectConstructorDTO;
import com.centernit.webportal.dto.admin.TranslationRequest;
import com.centernit.webportal.dto.admin.UpdatePriceRequest;
import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.AdminCourseService;
import com.centernit.webportal.service.AdminQuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/** Конструктор курсов (ADMIN, SUPERADMIN). */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
@RequiredArgsConstructor
public class AdminCourseController {

    private final AdminCourseService courseService;
    private final AdminQuizService quizService;
    private final CurrentUserService currentUser;

    @GetMapping("/courses/subjects")
    public List<SubjectConstructorDTO> subjects() {
        return courseService.getSubjects();
    }

    @PostMapping("/courses/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectConstructorDTO createSubject(@Valid @RequestBody CreateSubjectRequest request) {
        return courseService.createSubject(request, currentUser.getCurrentUser());
    }

    @PutMapping("/courses/subjects/{subjectId}/hidden")
    public MessageResponse setHidden(@PathVariable Long subjectId, @RequestParam boolean hidden) {
        courseService.setHidden(subjectId, hidden);
        return MessageResponse.of(hidden ? "Курс скрыт из каталога" : "Курс показан в каталоге");
    }

    @PutMapping("/courses/subjects/{subjectId}/price")
    public MessageResponse updatePrice(@PathVariable Long subjectId, @Valid @RequestBody UpdatePriceRequest request) {
        courseService.updatePrice(subjectId, request.getPrice());
        return MessageResponse.of("Цена обновлена");
    }

    @PostMapping("/courses/subjects/{subjectId}/translation")
    public MessageResponse addSubjectTranslation(@PathVariable Long subjectId,
                                                 @Valid @RequestBody TranslationRequest request) {
        courseService.addSubjectTranslation(subjectId, request);
        return MessageResponse.of("Перевод сохранён");
    }

    @DeleteMapping("/courses/subjects/{subjectId}")
    public MessageResponse deleteSubject(@PathVariable Long subjectId) {
        String title = courseService.deleteSubject(subjectId);
        return MessageResponse.of("Курс «" + title + "» удалён");
    }

    @GetMapping("/courses/subjects/{subjectId}/lessons")
    public List<AdminLessonDTO> lessons(@PathVariable Long subjectId) {
        return courseService.getLessons(subjectId);
    }

    @PostMapping(value = "/courses/subjects/{subjectId}/lessons-multi", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createLesson(@PathVariable Long subjectId,
                                            @RequestParam(value = "language", required = false) String language,
                                            @RequestParam("title") String title,
                                            @RequestParam(value = "textMaterial", required = false) String textMaterial,
                                            @RequestPart(value = "videoFile", required = false) MultipartFile videoFile) {
        Long id = courseService.createLesson(subjectId, language, title, textMaterial, videoFile);
        return Map.of("id", id, "message", "Урок создан");
    }

    @PostMapping("/courses/lessons/{lessonId}/translation")
    public MessageResponse addLessonTranslation(@PathVariable Long lessonId,
                                                @Valid @RequestBody LessonTranslationRequest request) {
        courseService.addLessonTranslation(lessonId, request);
        return MessageResponse.of("Перевод сохранён");
    }

    @PostMapping(value = "/courses/lessons/{lessonId}/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MessageResponse uploadVideo(@PathVariable Long lessonId, @RequestPart("videoFile") MultipartFile videoFile) {
        courseService.uploadVideo(lessonId, videoFile);
        return MessageResponse.of("Видео прикреплено к уроку");
    }

    @DeleteMapping("/courses/lessons/{lessonId}")
    public MessageResponse deleteLesson(@PathVariable Long lessonId) {
        courseService.deleteLesson(lessonId);
        return MessageResponse.of("Урок удалён");
    }

    /** Путь сохранён прежним (/management/...), чтобы не ломать фронтенд. */
    @PostMapping("/management/subjects/{subjectId}/quiz-questions")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse addQuizQuestion(@PathVariable Long subjectId,
                                           @Valid @RequestBody CreateQuizQuestionRequest request) {
        quizService.addQuestion(subjectId, request);
        return MessageResponse.of("Вопрос добавлен");
    }
}
