package com.centernit.webportal.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LanguageTest {

    @ParameterizedTest
    @ValueSource(strings = {"kk", "KK", "kz", "KZ", "kaz", "kk-KZ", "kk,ru;q=0.9", " kk "})
    void parsesKazakhVariants(String raw) {
        assertThat(Language.from(raw)).isEqualTo(Language.KZ);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ru", "RU", "ru-RU,ru;q=0.9,en;q=0.8", "en", ""})
    void everythingElseFallsBackToRussian(String raw) {
        assertThat(Language.from(raw)).isEqualTo(Language.RU);
    }

    @Test
    void nullIsDefault() {
        assertThat(Language.from(null)).isEqualTo(Language.DEFAULT);
    }

    @Test
    void strictParsingRejectsUnknownLanguage() {
        assertThatThrownBy(() -> Language.parseStrict("en")).isInstanceOf(IllegalArgumentException.class);
        assertThat(Language.parseStrict("KZ")).isEqualTo(Language.KZ);
    }

    @Test
    void codesUsedInDbAndUi() {
        assertThat(Language.KZ.code()).isEqualTo("KZ");
        assertThat(Language.KZ.uiCode()).isEqualTo("kk");
    }
}
