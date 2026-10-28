package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "portal_notifications", indexes = @Index(columnList = "user_id, read_at"))
@Getter
@Setter
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    /** Подстановка в текст (например, название курса). */
    @Column(length = 500)
    private String param;

    /** Внутренняя ссылка фронтенда, куда ведёт уведомление. */
    private String link;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** Имя колонки задано явно: на него ссылается индекс в @Table. */
    @Column(name = "read_at")
    private LocalDateTime readAt;
}
