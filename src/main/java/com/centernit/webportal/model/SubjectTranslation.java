package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name = "portal_subject_translations")
@Getter
@Setter
public class SubjectTranslation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable =false)
    private Subject subject;

    @Column(nullable = false,length = 2)
    private String language;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** Перевод задач курса (по строке на задачу). */
    @Column(columnDefinition = "TEXT")
    private String objectives;
}
