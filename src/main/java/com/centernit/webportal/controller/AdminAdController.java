package com.centernit.webportal.controller;

import com.centernit.webportal.model.Advertisement;
import com.centernit.webportal.repository.AdvertisementRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/advertisements")
// Защита на уровне контроллера: пускаем только ADMIN и SUPER роли
@PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_SUPERADMIN')")
//@CrossOrigin(origins = "http://localhost:4200")
public class AdminAdController {

    @Value("${storage.adv-dir}")
    private String advDir;

    private final AdvertisementRepository advertisementRepository;

    public AdminAdController(AdvertisementRepository advertisementRepository) {
        this.advertisementRepository = advertisementRepository;
    }

    // 1. Добавить новое рекламное объявление / баннер
    @PostMapping("/create")
    public ResponseEntity<?> createAd(
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "linkUrl", required = false) String linkUrl,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        try {
            // Валидация: если нет ни текста, ни картинки, то создавать нечего
            if ((image == null || image.isEmpty()) && (title == null || title.trim().isEmpty())) {
                return ResponseEntity.badRequest().body("Ошибка: Баннер должен содержать либо изображение, либо заголовок!");
            }

            Advertisement ad = new Advertisement();

            // Корректно сохраняем пустые строки как null или очищенный текст
            ad.setTitle(title != null ? title.trim() : null);
            ad.setDescription(description != null ? description.trim() : null);
            ad.setLinkUrl(linkUrl != null ? linkUrl.trim() : null);

            // Сохранение картинки на диск
            if (image != null && !image.isEmpty()) {
                File directory = new File(advDir);
                if (!directory.exists()) {
                    directory.mkdirs();
                }

                String uniqueName = UUID.randomUUID().toString() + "_" + image.getOriginalFilename();
                Path targetPath = Paths.get(advDir, uniqueName);
                Files.copy(image.getInputStream(), targetPath);

                ad.setImageUrl("/api/public/advertisements/images/" + uniqueName);
            }

            advertisementRepository.save(ad);
            return ResponseEntity.ok(ad);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Ошибка при создании рекламы: " + e.getMessage());
        }
    }

    // 2. Включить / Выключить баннер (смена статуса активен/неактивен)
    @PutMapping("/{id}/toggle")
    public ResponseEntity<?> toggleAdStatus(@PathVariable Long id, @RequestParam boolean active) {
        return advertisementRepository.findById(id)
                .map(ad -> {
                    ad.setActive(active);
                    advertisementRepository.save(ad);
                    // Всегда возвращаем актуальный список после изменения
                    return ResponseEntity.ok(advertisementRepository.findAll());
                })
                .orElseGet(() -> {
                    // Возвращаем пустой список или статус ошибки,
                    // который фронт поймет правильно
                    return ResponseEntity.status(404).body(null);
                });
    }

    // 3. Полностью удалить рекламу
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteAd(@PathVariable Long id) {
        if (advertisementRepository.existsById(id)) {
            advertisementRepository.deleteById(id);
            return ResponseEntity.ok(advertisementRepository.findAll());
        }
        return ResponseEntity.status(404).body("Реклама не найдена");
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllAdvertisements() {
        return ResponseEntity.ok(advertisementRepository.findAll());
    }
}
