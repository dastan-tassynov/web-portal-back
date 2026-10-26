package com.centernit.webportal.service;

import com.centernit.webportal.model.QuizAnswer;
import com.centernit.webportal.model.QuizQuestion;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Регрессия на уязвимость «один правильный ответ = 100%». */
class QuizScoringTest {

    @Test
    void scoreIsCalculatedFromIssuedQuestionsNotFromSubmittedAnswers() {
        List<QuizQuestion> questions = List.of(question(1, 11, 12), question(2, 21, 22), question(3, 31, 32), question(4, 41, 42));

        // Студент ответил только на один вопрос — и правильно
        int correct = QuizService.countCorrect(questions, Map.of(1L, 11L));

        assertThat(correct).isEqualTo(1);
        assertThat(QuizService.scorePercent(correct, questions.size())).isEqualTo(25);
    }

    @Test
    void answerFromAnotherQuestionIsNotCounted() {
        List<QuizQuestion> questions = List.of(question(1, 11, 12), question(2, 21, 22));

        // На вопрос 1 подставлен правильный ответ вопроса 2
        int correct = QuizService.countCorrect(questions, Map.of(1L, 21L));

        assertThat(correct).isZero();
    }

    @Test
    void answersToQuestionsOutsideTheAttemptAreIgnored() {
        List<QuizQuestion> questions = List.of(question(1, 11, 12));
        Map<Long, Long> answers = new HashMap<>();
        answers.put(1L, 11L);
        answers.put(99L, 991L);

        assertThat(QuizService.countCorrect(questions, answers)).isEqualTo(1);
    }

    @Test
    void allCorrectGivesHundredPercent() {
        List<QuizQuestion> questions = List.of(question(1, 11, 12), question(2, 21, 22));
        int correct = QuizService.countCorrect(questions, Map.of(1L, 11L, 2L, 21L));
        assertThat(QuizService.scorePercent(correct, 2)).isEqualTo(100);
    }

    @Test
    void emptyAttemptScoresZero() {
        assertThat(QuizService.scorePercent(0, 0)).isZero();
        assertThat(QuizService.countCorrect(List.of(), null)).isZero();
    }

    /** Вопрос, где первый ответ правильный, второй — нет. */
    private static QuizQuestion question(long id, long correctId, long wrongId) {
        QuizQuestion q = new QuizQuestion();
        q.setId(id);
        q.getAnswers().add(answer(correctId, true, q));
        q.getAnswers().add(answer(wrongId, false, q));
        return q;
    }

    private static QuizAnswer answer(long id, boolean correct, QuizQuestion q) {
        QuizAnswer a = new QuizAnswer();
        a.setId(id);
        a.setCorrect(correct);
        a.setQuestion(q);
        return a;
    }
}
