package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.quiz.QuizAnswerDTO;
import com.centernit.webportal.dto.quiz.QuizAttemptResponse;
import com.centernit.webportal.dto.quiz.QuizQuestionDTO;
import com.centernit.webportal.dto.quiz.QuizResultResponse;
import com.centernit.webportal.dto.quiz.QuizSubmitRequest;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.QuizAnswer;
import com.centernit.webportal.model.QuizAnswerTranslation;
import com.centernit.webportal.model.QuizAttempt;
import com.centernit.webportal.model.QuizQuestion;
import com.centernit.webportal.model.QuizQuestionTranslation;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.QuizAnswerTranslationRepository;
import com.centernit.webportal.repository.QuizAttemptRepository;
import com.centernit.webportal.repository.QuizQuestionRepository;
import com.centernit.webportal.repository.QuizQuestionTranslationRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import com.centernit.webportal.exception.QuizLockedException;
import com.centernit.webportal.model.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Контрольное тестирование.
 * <ol>
 *     <li>{@link #startAttempt} выдаёт случайные вопросы и запоминает их в {@link QuizAttempt};</li>
 *     <li>{@link #submitAttempt} проверяет ответы только по выданным вопросам: процент считается
 *     от числа выданных вопросов, неотвеченный вопрос = ошибка, ответ «чужого» вопроса не засчитывается;</li>
 *     <li>каждая попытка принимается один раз, однажды сданный курс не «разсдаётся».</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuizService {

    private final QuizQuestionRepository questionRepository;
    private final QuizQuestionTranslationRepository questionTranslationRepository;
    private final QuizAnswerTranslationRepository answerTranslationRepository;
    private final QuizAttemptRepository attemptRepository;
    private final UserCourseProgressRepository progressRepository;
    private final CourseAccessService accessService;
    private final CertificateService certificateService;
    private final ActivityService activityService;
    private final NotificationService notificationService;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional
    public QuizAttemptResponse startAttempt(User user, Long subjectId, Language language) {
        Subject subject = accessService.getSubject(subjectId);
        accessService.requireAccess(user, subject);
        ensureNotCompleted(user, subjectId);
        ensureAttemptsLeft(user, subjectId);

        List<Long> questionIds = questionRepository.findRandomIdsBySubject(
                        subjectId, properties.getQuiz().getQuestionsPerAttempt())
                .stream()
                .map(Number::longValue)
                .collect(Collectors.toList());
        if (questionIds.isEmpty()) {
            throw new NotFoundException("Для этого курса ещё не добавлены вопросы теста");
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setUser(user);
        attempt.setSubject(subject);
        attempt.setQuestionIds(new ArrayList<>(questionIds));
        attempt.setCreatedAt(LocalDateTime.now(clock));
        attempt = attemptRepository.save(attempt);

        return new QuizAttemptResponse(
                attempt.getId(),
                subjectId,
                properties.getQuiz().getPassingScorePercent(),
                toDtos(loadInOrder(questionIds), language));
    }

    @Transactional
    public QuizResultResponse submitAttempt(User user, Long subjectId, QuizSubmitRequest request, Language language) {
        QuizAttempt attempt = attemptRepository.findByIdAndUserId(request.getAttemptId(), user.getId())
                .orElseThrow(() -> new NotFoundException("Попытка теста не найдена"));
        if (!attempt.getSubject().getId().equals(subjectId)) {
            throw new BadRequestException("Попытка относится к другому курсу");
        }
        if (attempt.isSubmitted()) {
            throw new ConflictException("Эта попытка уже отправлена. Начните тест заново.");
        }
        ensureNotCompleted(user, subjectId);
        ensureAttemptsLeft(user, subjectId);

        List<QuizQuestion> questions = loadInOrder(attempt.getQuestionIds());
        int correct = countCorrect(questions, request.getAnswers());
        int total = attempt.getQuestionIds().size();
        int score = scorePercent(correct, total);
        int passingScore = properties.getQuiz().getPassingScorePercent();
        boolean passed = score >= passingScore;

        LocalDateTime now = LocalDateTime.now(clock);
        attempt.setSubmittedAt(now);
        attempt.setScorePercent(score);

        UserCourseProgress progress = accessService.enroll(user, attempt.getSubject());
        progress.setAttemptsCount((progress.getAttemptsCount() == null ? 0 : progress.getAttemptsCount()) + 1);
        progress.setLastScore(score);
        progress.setLastAttemptDate(now);
        int maxAttempts = properties.getQuiz().getMaxAttempts();
        if (passed) {
            progress.setCompleted(true);
            // без анкеты сертификат выдаётся позже — сразу после её заполнения
            if (!CertificateService.surveyMissing(user)) {
                certificateService.ensureIssued(user, attempt.getSubject(), language);
            }
        } else if (progress.isQuizLocked(maxAttempts)) {
            notificationService.notify(user, NotificationType.QUIZ_LOCKED, attempt.getSubject().getTitle(), "/profile/courses");
            log.info("Quiz locked: user={}, subject={}, attempts={}", user.getId(), subjectId, progress.getAttemptsCount());
        }
        activityService.recordToday(user);
        log.info("Quiz submitted: user={}, subject={}, score={}%, passed={}", user.getId(), subjectId, score, passed);

        return QuizResultResponse.builder()
                .completed(progress.isCompleted())
                .passed(passed)
                .lastScore(score)
                .correctCount(correct)
                .totalQuestions(total)
                .attemptsCount(progress.getAttemptsCount())
                .attemptsLeft(progress.attemptsLeft(maxAttempts))
                .maxAttempts(maxAttempts)
                .passingScorePercent(passingScore)
                .build();
    }

    /** Процент правильных ответов от числа ВЫДАННЫХ вопросов (округление вниз). */
    static int scorePercent(int correct, int total) {
        return total == 0 ? 0 : correct * 100 / total;
    }

    /**
     * Ответ засчитывается, только если он принадлежит этому вопросу и помечен как правильный.
     * Ответы на вопросы, которых не было в попытке, игнорируются.
     */
    static int countCorrect(List<QuizQuestion> questions, Map<Long, Long> studentAnswers) {
        Map<Long, Long> answers = studentAnswers == null ? Map.of() : studentAnswers;
        int correct = 0;
        for (QuizQuestion question : questions) {
            Long chosenAnswerId = answers.get(question.getId());
            if (chosenAnswerId == null) {
                continue;
            }
            boolean right = question.getAnswers().stream()
                    .anyMatch(answer -> chosenAnswerId.equals(answer.getId()) && answer.isCorrect());
            if (right) {
                correct++;
            }
        }
        return correct;
    }

    private void ensureNotCompleted(User user, Long subjectId) {
        progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                .filter(UserCourseProgress::isCompleted)
                .ifPresent(p -> {
                    throw new ConflictException("Курс уже успешно сдан. Повторное прохождение не требуется.");
                });
    }

    /** После max-attempts неудачных попыток тест закрыт, пока администратор не откроет новые. */
    private void ensureAttemptsLeft(User user, Long subjectId) {
        int max = properties.getQuiz().getMaxAttempts();
        progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                .filter(p -> p.isQuizLocked(max))
                .ifPresent(p -> {
                    throw new QuizLockedException();
                });
    }

    private List<QuizQuestion> loadInOrder(List<Long> ids) {
        Map<Long, QuizQuestion> byId = questionRepository.findByIdIn(ids).stream()
                .collect(Collectors.toMap(QuizQuestion::getId, Function.identity(), (a, b) -> a));
        return ids.stream().map(byId::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private List<QuizQuestionDTO> toDtos(List<QuizQuestion> questions, Language language) {
        List<Long> questionIds = questions.stream().map(QuizQuestion::getId).collect(Collectors.toList());
        List<Long> answerIds = questions.stream()
                .flatMap(q -> q.getAnswers().stream())
                .map(QuizAnswer::getId)
                .collect(Collectors.toList());

        Map<Long, String> questionTexts = withFallback(questionIds, language,
                (ids, lang) -> questionTranslationRepository.findByQuestionIdInAndLanguageIgnoreCase(ids, lang.code())
                        .stream()
                        .filter(t -> t.getQuestionText() != null)
                        .collect(Collectors.toMap(t -> t.getQuestion().getId(), QuizQuestionTranslation::getQuestionText, (a, b) -> a)));
        Map<Long, String> answerTexts = withFallback(answerIds, language,
                (ids, lang) -> answerTranslationRepository.findByAnswerIdInAndLanguageIgnoreCase(ids, lang.code())
                        .stream()
                        .filter(t -> t.getAnswerText() != null)
                        .collect(Collectors.toMap(t -> t.getAnswer().getId(), QuizAnswerTranslation::getAnswerText, (a, b) -> a)));

        List<QuizQuestionDTO> result = new ArrayList<>();
        for (QuizQuestion question : questions) {
            List<QuizAnswerDTO> answers = question.getAnswers().stream()
                    .map(a -> new QuizAnswerDTO(a.getId(), firstNonBlank(answerTexts.get(a.getId()), a.getAnswerText())))
                    .collect(Collectors.toCollection(ArrayList::new));
            // Правильный ответ не должен всегда стоять первым
            Collections.shuffle(answers);
            result.add(new QuizQuestionDTO(
                    question.getId(),
                    firstNonBlank(questionTexts.get(question.getId()), question.getQuestionText()),
                    answers));
        }
        return result;
    }

    /** Текст на нужном языке; если перевода нет — на любом другом доступном. */
    private static Map<Long, String> withFallback(List<Long> ids, Language preferred,
                                                  TranslationLoader loader) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> texts = new HashMap<>(loader.load(ids, preferred));
        for (Language other : Language.values()) {
            List<Long> missing = ids.stream().filter(id -> !texts.containsKey(id)).collect(Collectors.toList());
            if (missing.isEmpty()) {
                break;
            }
            if (other != preferred) {
                loader.load(missing, other).forEach(texts::putIfAbsent);
            }
        }
        return texts;
    }

    private static String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    @FunctionalInterface
    private interface TranslationLoader {
        Map<Long, String> load(Collection<Long> ids, Language language);
    }
}
