package com.centernit.webportal.model;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import com.fasterxml.jackson.annotation.JsonIgnore;
import javax.persistence.*;

@Entity
@Table(name = "portal_quiz_answers")
@Getter
@Setter
@ToString(exclude = "question")
public class QuizAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 1000, nullable = false)
    private String answerText; // Текст варианта ответа

    @Column(nullable = false)
    @JsonProperty("isCorrect")
    private boolean isCorrect; // Является ли ответ правильным

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    @JsonIgnore // Исключаем зацикливание при сериализации в JSON
    private QuizQuestion question;
}
