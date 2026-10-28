package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Пользователь портала. Сущность никогда не отдаётся в API напрямую (там хэш пароля и ИИН) —
 * только через DTO.
 */
@Entity
@Table(name = "portal_users")
@Getter
@Setter
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Логин — e-mail. */
    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(name = "iin", nullable = false)
    private String iin;

    /** ФИО одной строкой — используется в сертификатах и отчётах. Собирается из частей ниже. */
    private String fullName;
    private String lastName;
    private String firstName;
    private String middleName;
    private String phoneNumber;

    /** Область/город проживания. */
    private String region;
    /** Должность. */
    private String position;
    /** Место работы. */
    @Column(length = 300)
    private String workplace;

    /** Подтверждён ли e-mail кодом. null — старые аккаунты (до появления подтверждения), считаются подтверждёнными. */
    private Boolean emailVerified;

    public boolean isEmailConfirmed() {
        return !Boolean.FALSE.equals(emailVerified);
    }

    /** Когда пройдена анкета студента (обязательна перед обучением). */
    private LocalDateTime surveyCompletedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    private Set<Role> roles = new HashSet<>();

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    /** Администраторы и суперадмины видят все курсы без оплаты. */
    public boolean isStaff() {
        return hasRole(Role.ROLE_ADMIN) || hasRole(Role.ROLE_SUPERADMIN);
    }

    public String getDisplayName() {
        return fullName != null && !fullName.isBlank() ? fullName : username;
    }
}
