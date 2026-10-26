package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/** Разработчик программы курса (показывается на странице курса). */
@Entity
@Table(name = "portal_course_authors")
@Getter
@Setter
public class CourseAuthor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false, length = 200)
    private String fullName;

    @Column(length = 200)
    private String position;

    private int sortOrder;
}
