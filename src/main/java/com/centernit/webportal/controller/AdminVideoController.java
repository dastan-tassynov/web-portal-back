package com.centernit.webportal.controller;

import com.centernit.webportal.model.Lesson;
import com.centernit.webportal.model.LessonVideo;
import com.centernit.webportal.repository.LessonRepository;
import com.centernit.webportal.repository.LessonVideoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/videos")
//@CrossOrigin(origins = "http://localhost:4200")
public class AdminVideoController {
    private final LessonRepository lessonRepository;
    private final LessonVideoRepository lessonVideoRepository;

    public AdminVideoController(LessonRepository lessonRepository, LessonVideoRepository lessonVideoRepository) {
        this.lessonRepository = lessonRepository;
        this.lessonVideoRepository = lessonVideoRepository;
    }

    // Загрузить видеофайл и привязать к уроку
    @PostMapping("/upload/{lessonId}")
    public ResponseEntity<String> uploadVideo(
            @PathVariable Long lessonId,
            @RequestParam("file") MultipartFile file) {
        try {
            Lesson lesson = lessonRepository.findById(lessonId)
                    .orElseThrow(() -> new RuntimeException("Урок не найден"));

            // Проверяем, есть ли уже видео у этого урока, если есть — обновляем его
            LessonVideo video = lessonVideoRepository.findByLessonId(lessonId)
                    .orElse(new LessonVideo());

            video.setFileName(file.getOriginalFilename());
            video.setContentType(file.getContentType() != null ? file.getContentType() : "video/mp4");
//            video.setVideoBytes(file.getBytes()); // Читаем байты загруженного файла
            video.setLesson(lesson);

            lessonVideoRepository.save(video);

            return ResponseEntity.ok("Видеоурок успешно загружен и сохранен в БД для урока ID: " + lessonId);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Ошибка при загрузке видео: " + e.getMessage());
        }
    }
}
