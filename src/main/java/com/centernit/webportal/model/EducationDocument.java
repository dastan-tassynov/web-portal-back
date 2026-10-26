package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

/** Документ об образовании, загруженный пользователем в анкету (диплом, сертификат). */
@Entity
@Table(name = "portal_education_documents")
@Getter
@Setter
public class EducationDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Имя файла для показа (очищенное). На диске файл хранится под UUID. */
    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    private String storedPath;

    private String contentType;
    private long sizeBytes;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;
}
