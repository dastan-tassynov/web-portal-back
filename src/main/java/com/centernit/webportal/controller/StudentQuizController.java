package com.centernit.webportal.controller;

import com.centernit.webportal.dto.QuizQuestionDTO;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.UserRepository;
import com.centernit.webportal.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student/quiz")
//@CrossOrigin(origins = "http://localhost:4200")
public class StudentQuizController {
    private final QuizService quizService;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;

    public StudentQuizController(QuizService quizService, UserRepository userRepository, SubjectRepository subjectRepository) {
        this.quizService = quizService;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
    }

    // 1. Получить случайный тест по предмету
    @GetMapping("/generate/{subjectId}")
    public ResponseEntity<List<QuizQuestionDTO>> getTest(@PathVariable Long subjectId,
                                                      @RequestParam(defaultValue = "ru") String language) {
        List<QuizQuestionDTO> questions = quizService.generateTest(subjectId, language);
        return ResponseEntity.ok(questions);
    }

    // 2. Отправить ответы на проверку
    // Формат входного JSON: { "id_вопроса": "id_выбранного_ответа" }
    @PostMapping("/submit/{subjectId}")
    public ResponseEntity<?> submitTest(
            @PathVariable Long subjectId,
            @RequestBody Map<Long, Long> answers,
            Authentication authentication) { // ИСПРАВЛЕНО: используем Authentication вместо @AuthenticationPrincipal

        // Проверяем на случай, если запрос пришел без авторизации
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Пользователь не авторизован в системе"));
        }

        // Безопасно получаем имя пользователя (ИИН/логин)
        String username = authentication.getName();

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Текущий пользователь не найден"));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Предмет не найден"));

        UserCourseProgress result = quizService.checkAnswers(user, subject, answers);
        return ResponseEntity.ok(result);
    }

    // 3. Запрос на перепрохождение (сброс текущей неуспешной попытки)
    @PostMapping("/reset/{subjectId}")
    public ResponseEntity<?> resetProgress(
            @PathVariable Long subjectId,
            Authentication authentication) { // ИСПРАВЛЕНО: здесь тоже уходим от @AuthenticationPrincipal для надежности

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Пользователь не авторизован в системе");
        }

        String username = authentication.getName();

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Текущий пользователь не найден"));

        quizService.resetProgressForRetry(user.getId(), subjectId);
        return ResponseEntity.ok("Прогресс сброшен. Вы можете пройти курс и тесты заново.");
    }
}
