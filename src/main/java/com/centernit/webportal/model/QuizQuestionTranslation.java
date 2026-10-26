package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name="portal_question_translations")
@Getter
@Setter
public class QuizQuestionTranslation {

    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="question_id")
    private QuizQuestion question;

    @Column(nullable=false,length=2)
    private String language;

    @Column(length=2000)
    private String questionText;
}
