package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name="portal_answer_translations")
@Getter
@Setter
public class QuizAnswerTranslation {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="answer_id")
    private QuizAnswer answer;

    @Column(nullable=false,length=2)
    private String language;

    @Column(length=1000)
    private String answerText;
}
