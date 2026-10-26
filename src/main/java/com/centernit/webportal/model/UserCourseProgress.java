package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "portal_user_progress", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "subject_id"})
})
@Getter
@Setter
public class UserCourseProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false)
    private boolean isCompleted = false; // Сдан ли предмет

    private Integer lastScore; // Последний набранный процент (0-100)

    @Column(nullable = false)
    private Integer attemptsCount = 0; // Число попыток сдачи теста

    private LocalDateTime lastAttemptDate;

    @Column(name = "current_step_order", nullable = false)
    private Integer currentStepOrder = 1;
}
