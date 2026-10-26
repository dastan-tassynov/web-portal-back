package com.centernit.webportal.service;
import com.centernit.webportal.dto.QuizAnswerDTO;
import com.centernit.webportal.dto.QuizQuestionDTO;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class QuizService {
    private final QuizQuestionRepository questionRepository;
    private final UserCourseProgressRepository progressRepository;
    private final QuizAnswerRepository answerRepository;
    private final QuizQuestionTranslationRepository questionTranslationRepository;
    private final QuizAnswerTranslationRepository answerTranslationRepository;

    private final int PASSING_SCORE_PERCENT = 70; // Проходной балл по умолчанию

    public QuizService(QuizQuestionRepository questionRepository,
                       UserCourseProgressRepository progressRepository,
                       QuizAnswerRepository answerRepository, QuizQuestionTranslationRepository questionTranslationRepository, QuizAnswerTranslationRepository answerTranslationRepository) {
        this.questionRepository = questionRepository;
        this.progressRepository = progressRepository;
        this.answerRepository = answerRepository;
        this.questionTranslationRepository = questionTranslationRepository;
        this.answerTranslationRepository = answerTranslationRepository;
    }

    // Получить рандомный тест из 10 вопросов для предмета
    public List<QuizQuestionDTO> generateTest(Long subjectId, String language) {
        List<QuizQuestion> questions =
                questionRepository.findRandomQuestionsBySubject(subjectId, 10);


        return questions.stream().map(question -> {

            QuizQuestionDTO dto = new QuizQuestionDTO();

            dto.setId(question.getId());
            dto.setSubjectId(question.getSubject().getId());

            QuizQuestionTranslation questionTranslation =
                    questionTranslationRepository
                            .findByQuestionIdAndLanguage(question.getId(), language)
                            .orElseThrow(() ->
                                    new RuntimeException("Перевод вопроса не найден"));

            dto.setQuestionText(questionTranslation.getQuestionText());


            dto.setAnswers(
                    question.getAnswers().stream().map(answer -> {

                        QuizAnswerDTO answerDTO = new QuizAnswerDTO();

                        answerDTO.setId(answer.getId());


                        QuizAnswerTranslation answerTranslation =
                                answerTranslationRepository
                                        .findByAnswerIdAndLanguage(answer.getId(), language)
                                        .orElseThrow(() ->
                                                new RuntimeException("Перевод ответа не найден"));


                        answerDTO.setAnswerText(answerTranslation.getAnswerText());


                        return answerDTO;

                    }).collect(Collectors.toList())
            );


            return dto;

        }).collect(Collectors.toList());
    }

    // Проверить ответы студента
    @Transactional
    public UserCourseProgress checkAnswers(User user, Subject subject, Map<Long, Long> studentAnswers) {
        int totalQuestions = studentAnswers.size();
        if (totalQuestions == 0) {
            throw new IllegalArgumentException("Ответы отсутствуют");
        }

        int correctCount = 0;

        for (Map.Entry<Long, Long> entry : studentAnswers.entrySet()) {
            Long answerId = entry.getValue();
            QuizAnswer answer = answerRepository.findById(answerId)
                    .orElseThrow(() -> new RuntimeException("Вариант ответа не найден"));

            if (answer.isCorrect()) {
                correctCount++;
            }
        }

        // Вычисляем процент правильных ответов
        int scorePercent = (int) (((double) correctCount / totalQuestions) * 100);

        // Обновляем или создаем прогресс в БД
        UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(user.getId(), subject.getId())
                .orElse(new UserCourseProgress());

        progress.setUser(user);
        progress.setSubject(subject);
        progress.setLastScore(scorePercent);
        progress.setAttemptsCount(progress.getAttemptsCount() + 1);
        progress.setLastAttemptDate(LocalDateTime.now());

        // Проверка проходного балла
        if (scorePercent >= PASSING_SCORE_PERCENT) {
            progress.setCompleted(true);
        } else {
            progress.setCompleted(false); // Не набрал балл — курс считается заваленным
        }

        return progressRepository.save(progress);
    }

    // Логика сброса прогресса для перепрохождения курса
    @Transactional
    public void resetProgressForRetry(Long userId, Long subjectId) {
        UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(userId, subjectId)
                .orElseThrow(() -> new RuntimeException("Запись о прогрессе не найдена"));

        if (progress.isCompleted()) {
            throw new IllegalStateException("Курс уже успешно сдан. Перепрохождение не требуется.");
        }

        // Сбрасываем флаги прохождения, но оставляем историю попыток для аналитики суперадмина
        progress.setLastScore(0);
        progress.setCompleted(false);
        progressRepository.save(progress);
    }
}
