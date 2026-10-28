package com.centernit.webportal.model;

import org.springframework.util.StringUtils;

import java.util.stream.Collectors;
import java.util.stream.Stream;

/** ФИО одной строкой в порядке «Фамилия Имя Отчество» — так его ждут сертификаты и реестр Өрлеу. */
public final class ProfileNames {

    private ProfileNames() {
    }

    public static String join(String lastName, String firstName, String middleName) {
        return Stream.of(lastName, firstName, middleName)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .collect(Collectors.joining(" "));
    }
}
