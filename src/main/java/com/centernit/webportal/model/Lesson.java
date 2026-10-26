package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Type;

import javax.persistence.*;

@Entity
@Table(name = "portal_lessons")
@Getter
@Setter
public class Lesson {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title; // Название урока

    @Column(name = "step_order", nullable = false)
    private Integer stepOrder; // Порядковый номер урока внутри предмета

    // НОВОЕ ПОЛЕ ДЛЯ ТЕОРЕТИЧЕСКОГО МАТЕРИАЛА ЛЕКЦИИ
    @Column(name = "text_material", columnDefinition = "TEXT")
    @Type(type = "org.hibernate.type.TextType")
    private String textMaterial;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject; // К какому предмету относится урок
}
