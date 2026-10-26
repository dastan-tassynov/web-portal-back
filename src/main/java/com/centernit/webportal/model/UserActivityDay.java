package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDate;

/** День, в который пользователь учился (прошёл урок или тест). Для «серии дней» и «моей недели». */
@Entity
@Table(name = "portal_user_activity_days",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "day"}))
@Getter
@Setter
public class UserActivityDay {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDate day;
}
