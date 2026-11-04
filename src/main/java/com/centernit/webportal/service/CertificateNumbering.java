package com.centernit.webportal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.persistence.EntityManager;
import java.math.BigInteger;
import java.util.OptionalLong;

/**
 * Номера сертификатов сайта — свой диапазон 200001, 200002, … .
 * Telegram-бот нумерует с 10000 подряд, поэтому номера сайта с ним никогда не пересекутся,
 * а по номеру сразу видно, откуда сертификат: шестизначный на «2» — сайт, пятизначный — бот.
 */
@Service
@RequiredArgsConstructor
public class CertificateNumbering {

    /** Первый номер сайта — FIRST_NUMBER + 1. */
    static final long FIRST_NUMBER = 200_000;
    /** Ключ блокировки: два сертификата в одну секунду не получат один номер. */
    private static final long LOCK_KEY = 0x434F4E4954L; // "CONIT"

    private final EntityManager entityManager;

    /** Номер выдан сайтом (из его диапазона). */
    static boolean isSiteNumber(String number) {
        return number != null && number.matches("\\d{1,18}") && Long.parseLong(number) > FIRST_NUMBER;
    }

    /** Вызывать внутри транзакции выдачи: блокировка держится до её конца. */
    public String next() {
        entityManager.createNativeQuery("select 1 from pg_advisory_xact_lock(:key)").setParameter("key", LOCK_KEY).getSingleResult();
        Object siteMax = entityManager.createNativeQuery(
                "select max(cast(certificate_number as bigint)) from portal_certificates "
                        + "where certificate_number ~ '^[0-9]{1,18}$'").getSingleResult();
        return String.valueOf(nextNumber(toLong(siteMax)));
    }

    static long nextNumber(OptionalLong siteMax) {
        return Math.max(FIRST_NUMBER, siteMax.orElse(0)) + 1;
    }

    private static OptionalLong toLong(Object value) {
        if (value == null) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(value instanceof BigInteger ? ((BigInteger) value).longValue() : ((Number) value).longValue());
    }
}
