package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Выданный студенту вариант теста. Сервер запоминает, какие вопросы были выданы,
 * поэтому процент считается от числа выданных вопросов, а не от числа присланных ответов.
 * Каждая попытка принимается только один раз.
 */
@Entity
@Table(name = "portal_quiz_attempts")
@Getter
@Setter
public class QuizAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ElementCollection
    @CollectionTable(name = "portal_quiz_attempt_questions", joinColumns = @JoinColumn(name = "attempt_id"))
    @Column(name = "question_id", nullable = false)
    @OrderColumn(name = "position")
    private List<Long> questionIds = new ArrayList<>();

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime submittedAt;

    private Integer scorePercent;

    @Version
    private Long version;

    public boolean isSubmitted() {
        return submittedAt != null;
    }
}
