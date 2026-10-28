package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Заявка на смену ФИО. Нужна, когда у пользователя уже есть сертификаты:
 * ФИО в них и в реестре Өрлеу должно совпадать с документами, поэтому смену подтверждает администратор.
 */
@Entity
@Table(name = "portal_name_change_requests")
@Getter
@Setter
public class NameChangeRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String oldFullName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false)
    private String firstName;

    private String middleName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(length = 1000)
    private String adminComment;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime decidedAt;

    public String getNewFullName() {
        return ProfileNames.join(lastName, firstName, middleName);
    }
}
