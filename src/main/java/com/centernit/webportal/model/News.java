package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "portal_news")
@Getter
@Setter
public class News {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String titleRu;

    @Column(length = 300)
    private String titleKz;

    @Column(columnDefinition = "TEXT")
    private String bodyRu;

    @Column(columnDefinition = "TEXT")
    private String bodyKz;

    private String imageUrl;

    @Column(nullable = false)
    private LocalDateTime publishedAt;

    private boolean published = true;

    private long views;
}
