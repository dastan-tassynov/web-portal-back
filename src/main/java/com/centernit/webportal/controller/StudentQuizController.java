package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.quiz.QuizAttemptResponse;
import com.centernit.webportal.dto.quiz.QuizResultResponse;
import com.centernit.webportal.dto.quiz.QuizSubmitRequest;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/student/quiz/{subjectId}")
@RequiredArgsConstructor
public class StudentQuizController {

    private final QuizService quizService;
    private final CurrentUserService currentUser;

    /** Новая попытка: случайные вопросы курса. */
    @PostMapping("/start")
    public QuizAttemptResponse start(@PathVariable Long subjectId, Language lang) {
        return quizService.startAttempt(currentUser.getCurrentUser(), subjectId, lang);
    }

    @PostMapping("/submit")
    public QuizResultResponse submit(@PathVariable Long subjectId, @Valid @RequestBody QuizSubmitRequest request,
                                     Language lang) {
        return quizService.submitAttempt(currentUser.getCurrentUser(), subjectId, request, lang);
    }
}
