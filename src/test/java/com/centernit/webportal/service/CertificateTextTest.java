package com.centernit.webportal.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CertificateTextTest {

    @Test
    void shortTitleStaysOnOneLine() {
        assertThat(CertificateService.splitIntoTwoLines("Основы права", 7)).containsExactly("Основы права");
    }

    @Test
    void longTitleIsSplitInHalf() {
        String[] lines = CertificateService.splitIntoTwoLines("один два три четыре пять шесть семь восемь", 7);
        assertThat(lines).containsExactly("один два три четыре", "пять шесть семь восемь");
    }

    @Test
    void emptyTitleBecomesDash() {
        assertThat(CertificateService.splitIntoTwoLines("  ", 7)).containsExactly("-");
    }

    @Test
    void certificateNumberIsTakenFromWhatIsPrintedOnTheDocument() {
        assertThat(CertificateService.certificateNumber("№ 10123")).isEqualTo("10123");
        assertThat(CertificateService.certificateNumber("N10 123")).isEqualTo("10123");
        assertThat(CertificateService.certificateNumber("10123")).isEqualTo("10123");
        assertThat(CertificateService.certificateNumber("3f2b7c1e-1d2a-4b9e-9a51-0c7d2e6f8a10")).isNull();
    }

    @Test
    void nameIsShortenedForLookupByNumber() {
        assertThat(CertificateService.shortName("Тасынов Дастан Болатович")).isEqualTo("Тасынов Д. Б.");
        assertThat(CertificateService.shortName("Иванова")).isEqualTo("Иванова");
    }
}
