package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name = "portal_faq")
@Getter
@Setter
public class FaqItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String questionRu;

    @Column(length = 500)
    private String questionKz;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String answerRu;

    @Column(columnDefinition = "TEXT")
    private String answerKz;

    private int sortOrder;
}
