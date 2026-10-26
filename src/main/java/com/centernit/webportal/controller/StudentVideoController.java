package com.centernit.webportal.controller;

import com.centernit.webportal.service.LessonVideoService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/student/videos")
@RequiredArgsConstructor
public class StudentVideoController {

    private final LessonVideoService videoService;

    /**
     * Видео урока. Spring сам обрабатывает заголовок Range для Resource,
     * поэтому работает перемотка и браузер не качает файл целиком.
     */
    @GetMapping("/stream/lesson/{lessonId}")
    public ResponseEntity<Resource> stream(@PathVariable Long lessonId, @RequestParam String token) {
        LessonVideoService.VideoFile video = videoService.open(lessonId, token);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(video.getContentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(video.getResource());
    }
}
