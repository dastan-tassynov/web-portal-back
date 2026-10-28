package com.centernit.webportal.dto.student;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/** Анкета пользователя. ИИН и e-mail показываются, но не редактируются (на них завязаны вход и сертификаты). */
@Getter
@Builder
public class ProfileDTO {
    private final String email;
    private final String iin;
    private final String lastName;
    private final String firstName;
    private final String middleName;
    private final String fullName;
    private final String phoneNumber;
    private final String region;
    private final String position;
    private final String workplace;
    private final List<EducationDocumentDTO> documents;
    /** ФИО меняется только через заявку (уже выданы сертификаты). */
    private final boolean nameChangeNeedsApproval;
    /** ФИО из заявки, ожидающей решения администратора. */
    private final String pendingFullName;
    /** Процент заполнения анкеты (0–100). */
    private final int completeness;
}
