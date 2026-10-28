package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.exception.BadRequestException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Перенесённая из Telegram-бота логика: статусы Halyk, анкета, номера участников конкурсов. */
class BotFeaturesTest {

    private final ObjectMapper json = new ObjectMapper();

    private HalykClient.PaymentStatus.Result status(String body) throws Exception {
        return HalykClient.PaymentStatus.from(json.readTree(body)).getResult();
    }

    @Test
    void halykStatusesMapLikeTheBot() throws Exception {
        assertThat(status("{\"resultCode\":\"100\",\"transaction\":{\"statusName\":\"CHARGE\",\"id\":\"t1\"}}"))
                .isEqualTo(HalykClient.PaymentStatus.Result.PAID);
        assertThat(status("{\"resultCode\":\"100\",\"transaction\":{\"statusName\":\"AUTH\"}}"))
                .isEqualTo(HalykClient.PaymentStatus.Result.PAID);
        assertThat(status("{\"resultCode\":\"100\",\"transaction\":{\"statusName\":\"REJECT\"}}"))
                .isEqualTo(HalykClient.PaymentStatus.Result.FAILED);
        assertThat(status("{\"resultCode\":\"101\"}")).isEqualTo(HalykClient.PaymentStatus.Result.FAILED);
        assertThat(status("{\"resultCode\":\"102\"}")).isEqualTo(HalykClient.PaymentStatus.Result.NOT_FOUND);
        assertThat(status("{\"resultCode\":\"100\",\"transaction\":{\"statusName\":\"3D\"}}"))
                .isEqualTo(HalykClient.PaymentStatus.Result.PENDING);
    }

    @Test
    void amountIsSentWithoutTrailingZeros() {
        assertThat(HalykClient.formatAmount(new BigDecimal("18000.00"))).isEqualTo("18000");
        assertThat(HalykClient.formatAmount(new BigDecimal("1500.50"))).isEqualTo("1500.5");
    }

    @Test
    void participantNumbersArePadded() {
        assertThat(ContestEntryRegistrar.formatNumber(1)).isEqualTo("001");
        assertThat(ContestEntryRegistrar.formatNumber(42)).isEqualTo("042");
        assertThat(ContestEntryRegistrar.formatNumber(1234)).isEqualTo("1234");
    }

    @Test
    void contestTextFallsBackToOtherLanguage() {
        assertThat(ContestService.pick(Language.KZ, "Рус", "Қаз")).isEqualTo("Қаз");
        assertThat(ContestService.pick(Language.KZ, "Рус", " ")).isEqualTo("Рус");
        assertThat(ContestService.pick(Language.RU, null, "Қаз")).isEqualTo("Қаз");
    }

    @Test
    void surveyRequiresEveryAnswer() {
        Map<String, String> answers = fullSurvey();
        answers.remove("age");
        assertThatThrownBy(() -> SurveyService.validate(answers)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void surveyChoiceMustBeAnOptionUnlessOtherAllowed() {
        Map<String, String> answers = fullSurvey();
        answers.put("it_skills", "свой вариант");
        assertThatThrownBy(() -> SurveyService.validate(answers)).isInstanceOf(BadRequestException.class);

        Map<String, String> withOther = fullSurvey();
        withOther.put("goal", "Своя цель");
        assertThat(SurveyService.validate(withOther)).containsEntry("goal", "Своя цель");
    }

    private static Map<String, String> fullSurvey() {
        Map<String, String> answers = new HashMap<>();
        for (SurveyDefinition.Question q : SurveyDefinition.QUESTIONS) {
            answers.put(q.getKey(), q.isChoice() ? q.getOptions().get(0).getKey() : "ответ");
        }
        return answers;
    }
}
