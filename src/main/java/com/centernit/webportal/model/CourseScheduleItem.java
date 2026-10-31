package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Занятие в расписании курса (п. 24.3 Правил: «расписание учебных занятий» в LMS).
 * Время — местное (Казахстан), без часового пояса.
 */
@Entity
@Table(name = "portal_course_schedule", indexes = @Index(columnList = "subject_id, starts_at"))
@Getter
@Setter
public class CourseScheduleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    /** Длительность в минутах (1 академический час = 45 минут). */
    private Integer durationMinutes;

    /** LECTURE | WEBINAR | CONSULTATION | SELF_STUDY | TEST */
    @Column(nullable = false, length = 20)
    private String type;

    @Column(nullable = false, length = 300)
    private String title;

    /** Ссылка на вебинар/встречу — видна только слушателям курса. */
    @Column(length = 500)
    private String link;
}
