package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name="portal_lesson_translations")
@Getter
@Setter
public class LessonTranslation {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="lesson_id")
    private Lesson lesson;

    @Column(nullable=false,length=2)
    private String language;

    private String title;

    @Column(columnDefinition="TEXT")
    private String textMaterial;
}
