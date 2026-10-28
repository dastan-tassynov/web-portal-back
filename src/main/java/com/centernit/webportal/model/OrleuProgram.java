package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Утверждённая образовательная программа из Өрлеу (GET /op) — копия справочника, как в Telegram-боте.
 * По коду программы курс сайта попадает в группу предмета (Физика, Математика…) и в реестр.
 */
@Entity
@Table(name = "portal_orleu_programs")
@Getter
@Setter
public class OrleuProgram {
    /** programmId из Өрлеу. */
    @Id
    private Long id;

    /** programmUniqueCode — по нему курс сайта связан с программой. */
    @Column(nullable = false, unique = true, length = 100)
    private String code;

    @Column(length = 1000)
    private String name;

    private Long subjectId;
    @Column(length = 300)
    private String subjectRu;
    @Column(length = 300)
    private String subjectKz;

    @Column(length = 300)
    private String directionRu;
    @Column(length = 300)
    private String directionKz;

    @Column(length = 300)
    private String levelRu;
    @Column(length = 300)
    private String levelKz;

    private boolean enabled;

    private LocalDateTime syncedAt;
}
