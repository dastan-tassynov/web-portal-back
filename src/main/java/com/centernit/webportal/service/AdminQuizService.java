package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.admin.CreateQuizAnswerRequest;
import com.centernit.webportal.dto.admin.CreateQuizQuestionRequest;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.QuizAnswer;
import com.centernit.webportal.model.QuizAnswerTranslation;
import com.centernit.webportal.model.QuizQuestion;
import com.centernit.webportal.model.QuizQuestionTranslation;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.repository.QuizAnswerTranslationRepository;
import com.centernit.webportal.repository.QuizQuestionRepository;
import com.centernit.webportal.repository.QuizQuestionTranslationRepository;
import com.centernit.webportal.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminQuizService {

    private final SubjectRepository subjectRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizQuestionTranslationRepository questionTranslationRepository;
    private final QuizAnswerTranslationRepository answerTranslationRepository;

    /**
     * Создаёт вопрос с вариантами. Текст сохраняется и в основную запись (запасной вариант),
     * и как перевод на указанном языке.
     */
    @Transactional
    public Long addQuestion(Long subjectId, CreateQuizQuestionRequest request) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new NotFoundException("Курс не найден"));
        long correctCount = request.getAnswers().stream().filter(CreateQuizAnswerRequest::isCorrect).count();
        if (correctCount != 1) {
            throw new BadRequestException("Отметьте ровно один правильный ответ");
        }
        Language language = StringUtils.hasText(request.getLanguage())
                ? Language.parseStrict(request.getLanguage())
                : Language.from(subject.getLanguage());

        QuizQuestion question = new QuizQuestion();
        question.setSubject(subject);
        question.setQuestionText(request.getQuestionText().trim());
        for (CreateQuizAnswerRequest answerRequest : request.getAnswers()) {
            QuizAnswer answer = new QuizAnswer();
            answer.setQuestion(question);
            answer.setAnswerText(answerRequest.getAnswerText().trim());
            answer.setCorrect(answerRequest.isCorrect());
            question.getAnswers().add(answer);
        }
        QuizQuestion saved = questionRepository.save(question);

        QuizQuestionTranslation questionTranslation = new QuizQuestionTranslation();
        questionTranslation.setQuestion(saved);
        questionTranslation.setLanguage(language.code());
        questionTranslation.setQuestionText(saved.getQuestionText());
        questionTranslationRepository.save(questionTranslation);

        for (QuizAnswer answer : saved.getAnswers()) {
            QuizAnswerTranslation answerTranslation = new QuizAnswerTranslation();
            answerTranslation.setAnswer(answer);
            answerTranslation.setLanguage(language.code());
            answerTranslation.setAnswerText(answer.getAnswerText());
            answerTranslationRepository.save(answerTranslation);
        }
        log.info("Quiz question created: id={}, subject={}", saved.getId(), subjectId);
        return saved.getId();
    }
}
