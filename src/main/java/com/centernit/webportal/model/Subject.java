package com.centernit.webportal.model;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.*;

@Entity
@Table(name = "portal_subjects")
@Getter
@Setter
@ToString
public class Subject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String title; // Название предмета (например: "Математика", "Физика")

    @Column(columnDefinition = "TEXT")
    private String description; // Краткое описание курса

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    private Integer hours; // Количество часов курса (например: 72, 80)
    private String programCode;
    @Column(nullable =false, length = 2)
    private String language;
}
