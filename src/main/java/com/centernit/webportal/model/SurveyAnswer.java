package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/** Ответ на вопрос анкеты слушателя (см. SurveyDefinition). */
@Entity
@Table(name = "portal_survey_answers",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "question_key"}))
@Getter
@Setter
public class SurveyAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "question_key", nullable = false, length = 50)
    private String questionKey;

    /** Ключ варианта или свободный текст. */
    @Column(nullable = false, length = 1000)
    private String answer;
}
