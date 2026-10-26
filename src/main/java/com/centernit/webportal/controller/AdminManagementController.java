package com.centernit.webportal.controller;
import com.centernit.webportal.dto.CreateQuizAnswerDTO;
import com.centernit.webportal.dto.CreateQuizQuestionDTO;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.*;
import com.centernit.webportal.service.AdminReportService;
import com.centernit.webportal.service.AdminUserService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/management")
//@CrossOrigin(origins = "http://localhost:4200")
public class AdminManagementController {
    private final AdminUserService adminUserService;
    private final AdminReportService adminReportService;
    private final QuizQuestionRepository quizQuestionRepository;
    private final SubjectRepository subjectRepository;
    private final QuizQuestionTranslationRepository quizQuestionTranslationRepository;
    private final QuizAnswerTranslationRepository answerTranslationRepository;
    private final QuizAnswerRepository quizAnswerRepository;


    public AdminManagementController(AdminUserService adminUserService, AdminReportService adminReportService, QuizQuestionRepository questionRepository, SubjectRepository subjectRepository, QuizQuestionTranslationRepository quizQuestionTranslationRepository, QuizAnswerTranslationRepository answerTranslationRepository, QuizAnswerRepository quizAnswerRepository) {
        this.adminUserService = adminUserService;
        this.adminReportService = adminReportService;
        this.quizQuestionRepository = questionRepository;
        this.subjectRepository = subjectRepository;
        this.quizQuestionTranslationRepository = quizQuestionTranslationRepository;
        this.answerTranslationRepository = answerTranslationRepository;
        this.quizAnswerRepository = quizAnswerRepository;
    }

    // 1. Получить список всех пользователей системы
    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsersList() {
        return ResponseEntity.ok(adminUserService.getAllUsers());
    }

    // 2. Назначить пользователю новую роль
    @PutMapping("/users/{userId}/role")
    public ResponseEntity<User> changeRole(@PathVariable Long userId, @RequestParam Role role) {
        User updatedUser = adminUserService.updateUserRole(userId, role);
        return ResponseEntity.ok(updatedUser);
    }

    // 3. Сбросить пароль пользователю (например, если учитель забыл данные для входа)
    @PutMapping("/users/{userId}/reset-password")
    public ResponseEntity<String> forceResetPassword(@PathVariable Long userId, @RequestParam String newPassword) {
        adminUserService.resetUserPassword(userId, newPassword);
        return ResponseEntity.ok("Пароль пользователя успешно изменен.");
    }

    // 4. Скачать Excel-отчет ведомости успеваемости по предмету
    @GetMapping("/reports/excel/{subjectId}")
    public ResponseEntity<byte[]> downloadExcelReport(@PathVariable Long subjectId) {
        try {
            byte[] excelContent = adminReportService.generateSubjectReportExcel(subjectId);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDisposition(ContentDisposition.builder("attachment")
                    .filename("Subject_Report_" + subjectId + ".xlsx")
                    .build());

            return new ResponseEntity<>(excelContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(null);
        }
    }

    // Не забудь импортировать: com.centernit.webportal.model.QuizQuestion;
// и com.centernit.webportal.repository.QuizQuestionRepository;

    @PostMapping("/subjects/{subjectId}/quiz-questions")
    public ResponseEntity<?> addQuizQuestion(@PathVariable Long subjectId,
                                             @RequestBody CreateQuizQuestionDTO dto) {
        System.out.println("=== [DEBUG] Запрос дошел до контроллера! subjectId = " + subjectId);

        Subject subject =
                subjectRepository.findById(subjectId)
                        .orElseThrow(() ->
                                new RuntimeException("Курс не найден"));



        // создаем основной вопрос

        QuizQuestion question = new QuizQuestion();

        question.setSubject(subject);

        QuizQuestion savedQuestion =
                quizQuestionRepository.save(question);



        // создаем перевод вопроса

        QuizQuestionTranslation questionTranslation =
                new QuizQuestionTranslation();

        questionTranslation.setQuestion(savedQuestion);
        questionTranslation.setLanguage(dto.getLanguage());
        questionTranslation.setQuestionText(dto.getQuestionText());


        quizQuestionTranslationRepository.save(questionTranslation);



        // создаем ответы

        for(CreateQuizAnswerDTO answerDTO : dto.getAnswers()) {


            QuizAnswer answer = new QuizAnswer();

            answer.setCorrect(answerDTO.isCorrect());
            answer.setQuestion(savedQuestion);


            QuizAnswer savedAnswer =
                    quizAnswerRepository.save(answer);



            QuizAnswerTranslation answerTranslation =
                    new QuizAnswerTranslation();

            answerTranslation.setAnswer(savedAnswer);
            answerTranslation.setLanguage(dto.getLanguage());
            answerTranslation.setAnswerText(answerDTO.getAnswerText());


            answerTranslationRepository.save(answerTranslation);

        }


        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Вопрос успешно добавлен"
                )
        );
    }
}
