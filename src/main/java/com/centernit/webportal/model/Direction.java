package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

/** Направление обучения в каталоге: «Дошкольное», «Общее среднее», «ТиППО» и т.п. */
@Entity
@Table(name = "portal_directions")
@Getter
@Setter
public class Direction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titleRu;

    @Column(nullable = false, length = 200)
    private String titleKz;

    /** Эмодзи-иконка для вкладки каталога. */
    @Column(length = 16)
    private String icon;

    private int sortOrder;
}
