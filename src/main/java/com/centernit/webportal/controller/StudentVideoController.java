package com.centernit.webportal.controller;
import com.centernit.webportal.model.LessonVideo;
import com.centernit.webportal.repository.LessonVideoRepository;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourceRegion;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;

@RestController
@RequestMapping("/api/student/videos")
//@CrossOrigin(origins = "http://localhost:4200")
public class StudentVideoController {
    private final LessonVideoRepository lessonVideoRepository;

    public StudentVideoController(LessonVideoRepository lessonVideoRepository) {
        this.lessonVideoRepository = lessonVideoRepository;
    }

    // Потоковое воспроизведение видео (стриминг по ID урока)
    // Студент отправляет запрос сюда, вставляя ссылку в тег <video> на сайте
    @GetMapping(value = "/stream/lesson/{lessonId}")
    public ResponseEntity<Resource> streamLessonVideo(@PathVariable Long lessonId) throws IOException {
        LessonVideo video = lessonVideoRepository.findByLessonId(lessonId)
                .orElseThrow(() -> new RuntimeException("Видео не найдено"));

        File file = new File(video.getFilePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(file);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(video.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + video.getFileName() + "\"")
                .body(resource);
    }
}
