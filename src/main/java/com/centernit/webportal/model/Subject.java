package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "portal_subjects")
@Getter
@Setter
public class Subject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Название на основном языке курса (переводы — в {@link SubjectTranslation}). */
    @Column(nullable = false, unique = true)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    /** Количество академических часов (72, 80...). */
    private Integer hours;

    /** Код образовательной программы — по нему курсы группируются на дашборде. */
    private String programCode;

    /** Основной язык курса: "RU" / "KZ" (см. {@link com.centernit.webportal.common.Language}). */
    @Column(nullable = false, length = 2)
    private String language;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "direction_id")
    private Direction direction;

    /** «Что освоите / задачи курса» — по одной задаче на строку. */
    @Column(columnDefinition = "TEXT")
    private String objectives;

    /** PDF-план курса на диске (кнопка «Скачать план»). */
    private String planPath;

    /** Цена в тенге. null или 0 — курс бесплатный. */
    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    /** Скрыт из каталога (как «выключенный» курс в боте). null — виден. Купившие сохраняют доступ. */
    private Boolean hidden;

    /**
     * Материалы посткурсового сопровождения (п. 24.4 Правил): методические материалы, ссылки, консультации.
     * HTML (в т.ч. из Word) или простой текст. Открываются слушателю после сдачи итогового теста.
     */
    @Column(columnDefinition = "TEXT")
    private String postCourseMaterials;

    public boolean isHiddenFromCatalog() {
        return Boolean.TRUE.equals(hidden);
    }

    public boolean isFree() {
        return price == null || price.signum() <= 0;
    }
}
