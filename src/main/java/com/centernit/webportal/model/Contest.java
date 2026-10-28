package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Конкурс/фестиваль с номинациями (раздел «Конкурсы» из Telegram-бота). */
@Entity
@Table(name = "portal_contests")
@Getter
@Setter
public class Contest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String titleRu;

    @Column(nullable = false, length = 300)
    private String titleKz;

    /** Этапы, сроки, участники — свободный текст. */
    @Column(columnDefinition = "TEXT")
    private String descriptionRu;

    @Column(columnDefinition = "TEXT")
    private String descriptionKz;

    /** Стоимость участия в одной номинации, тг. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    /** Куда участники отправляют конкурсные материалы. */
    @Column(length = 300)
    private String materialsEmail;

    private boolean active;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "contest", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<ContestNomination> nominations = new ArrayList<>();
}
