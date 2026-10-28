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

    /** Дата зачисления на курс — «дата начала обучения» для реестра Өрлеу. */
    private LocalDateTime enrolledAt;

    /**
     * Сколько всего попыток теста разрешено. null — по умолчанию (app.quiz.max-attempts).
     * Администратор при разблокировке добавляет ещё столько же попыток.
     */
    private Integer attemptsAllowed;

    /** Сколько попыток осталось (для уже сдавших — не важно). */
    public int attemptsLeft(int defaultMax) {
        int allowed = attemptsAllowed != null ? attemptsAllowed : defaultMax;
        int used = attemptsCount == null ? 0 : attemptsCount;
        return Math.max(0, allowed - used);
    }

    /** Тест заблокирован: попытки кончились, а курс не сдан. */
    public boolean isQuizLocked(int defaultMax) {
        return !isCompleted && attemptsLeft(defaultMax) == 0;
    }

    @Column(name = "current_step_order", nullable = false)
    private Integer currentStepOrder = 1;
}
