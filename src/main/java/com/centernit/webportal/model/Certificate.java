package com.centernit.webportal.model;
import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "portal_certificates")
@Getter
@Setter
public class Certificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String uuid; // Уникальный идентификатор сертификата для QR-кода

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false)
    private LocalDateTime issuedAt;

    private String certificateNumber; // Официальный номер (например: №2026-0001)

    private String lang; // Язык документа: "ru" или "kk"

    // ---- передача в реестр (LMS) Өрлеу

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private OrleuSyncStatus orleuStatus;

    /** Причина отказа/сбоя — показывается администратору. */
    @Column(length = 1000)
    private String orleuError;

    private Integer orleuAttempts;

    private LocalDateTime orleuSentAt;

    /** ID записи слушателя в реестре (pedId) — нужен для обновления ФИО. */
    private Long orleuPedId;
}
