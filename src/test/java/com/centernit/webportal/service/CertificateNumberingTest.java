package com.centernit.webportal.service;

import org.junit.jupiter.api.Test;

import java.util.OptionalLong;

import static org.assertj.core.api.Assertions.assertThat;

class CertificateNumberingTest {

    @Test
    void siteStartsAt200001() {
        assertThat(CertificateNumbering.nextNumber(OptionalLong.empty())).isEqualTo(200_001);
        // старые номера сайта «10000 + id» диапазон не сбивают
        assertThat(CertificateNumbering.nextNumber(OptionalLong.of(10_004))).isEqualTo(200_001);
    }

    @Test
    void continuesAfterTheLastSiteNumber() {
        assertThat(CertificateNumbering.nextNumber(OptionalLong.of(200_017))).isEqualTo(200_018);
    }

    @Test
    void botNumbersAreNotSiteNumbers() {
        assertThat(CertificateNumbering.isSiteNumber("12325")).isFalse();
        assertThat(CertificateNumbering.isSiteNumber("10004")).isFalse();
        assertThat(CertificateNumbering.isSiteNumber("200001")).isTrue();
        assertThat(CertificateNumbering.isSiteNumber(null)).isFalse();
    }
}
