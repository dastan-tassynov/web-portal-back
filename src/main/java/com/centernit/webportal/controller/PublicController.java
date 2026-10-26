package com.centernit.webportal.controller;
import com.centernit.webportal.repository.AdvertisementRepository;
import com.centernit.webportal.service.DocumentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.core.io.Resource;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/api/public")
//@CrossOrigin(origins = "http://localhost:4200")
public class PublicController {
    @GetMapping("/welcome")
    public String welcome() {
        return "Добро пожаловать на qPortal! Базовая безопасность настроена.";
    }

    private final AdvertisementRepository advertisementRepository;
    private final DocumentService documentService;

    // Не забудь внедрить репозиторий через конструктор PublicController!
    public PublicController(AdvertisementRepository advertisementRepository, DocumentService documentService) {
        this.advertisementRepository = advertisementRepository;
        this.documentService = documentService;
    }

    // 1. Получить список всех активных баннеров для карусели/сетки на фронтенде
// Маршрут: GET /api/public/advertisements/active
    @GetMapping("/advertisements/active")
    public ResponseEntity<?> getActiveAds() {
        return ResponseEntity.ok(advertisementRepository.findByActiveTrueOrderByCreatedAtDesc());
    }
    @Value("${storage.adv-dir}")
    private String advDir;

    // 2. Отдача физического файла картинки баннера в браузер
// Маршрут: GET /api/public/advertisements/images/{fileName}
//    @GetMapping("/advertisements/images/{fileName}")
//    public ResponseEntity<org.springframework.core.io.Resource> getAdImage(@PathVariable String fileName) {
//        try {
//            Path filePath = Paths.get(advDir).resolve(fileName).normalize();
//            org.springframework.core.io.Resource resource = new org.springframework.core.io.UrlResource(filePath.toUri());
//
//            if (resource.exists()) {
//                return ResponseEntity.ok()
//                        .contentType(MediaType.IMAGE_JPEG) // Или определять динамически
//                        .body(resource);
//            } else {
//                return ResponseEntity.notFound().build();
//            }
//        } catch (Exception e) {
//            return ResponseEntity.internalServerError().build();
//        }
//    }

    @GetMapping("/documents/{id}")
    public ResponseEntity<Resource> streamPdf(@PathVariable String id) throws FileNotFoundException {
        File file = documentService.getFileAsResource(id);
        InputStreamResource resource = new InputStreamResource(new FileInputStream(file));

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"document.pdf\"")
                .contentLength(file.length())
                .contentType(MediaType.APPLICATION_PDF)
                .body(resource);
    }
}
