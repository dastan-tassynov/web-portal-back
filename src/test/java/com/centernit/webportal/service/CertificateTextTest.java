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
}
