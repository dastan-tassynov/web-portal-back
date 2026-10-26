package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;
import javax.persistence.*;

@Entity
@Table(name = "portal_lesson_videos")
@Getter
@Setter
public class LessonVideo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String contentType; // video/mp4

//    @Lob
//    @Column(name = "video_bytes", columnDefinition = "BYTEA", nullable = false)
//    private byte[] videoBytes; // Бинарные данные самого видео

    private String filePath;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson; // К какому конкретно уроку привязано видео
}
