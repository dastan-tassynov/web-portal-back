package com.centernit.webportal.controller;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.*;
import com.centernit.webportal.service.CertificateService;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/student/certificates")
//@CrossOrigin(origins = "http://localhost:4200")
public class StudentCertificateController {
    private final CertificateService certificateService;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final UserCourseProgressRepository progressRepository;

    public StudentCertificateController(CertificateService certificateService,
                                        UserRepository userRepository,
                                        SubjectRepository subjectRepository,
                                        UserCourseProgressRepository progressRepository,
                                        CertificateRepository certificateRepository) {
        this.certificateService = certificateService;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.progressRepository = progressRepository;
    }

    /**
     * Вспомогательный метод для безопасного и надежного извлечения username пользователя.
     * Избавляет от ошибок 403 Forbidden и проблем с фильтрами Spring Security.
     */
    private String getCurrentUsername() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("Пользователь не авторизован в системе (Authentication context is null)");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof org.springframework.security.core.userdetails.UserDetails) {
            return ((org.springframework.security.core.userdetails.UserDetails) principal).getUsername();
        } else {
            return principal.toString();
        }
    }

    @GetMapping("/download/{subjectId}")
    public ResponseEntity<byte[]> downloadCertificate(
            @PathVariable Long subjectId,
            @RequestParam(defaultValue = "ru") String lang,
            @RequestParam(defaultValue = "true") boolean useStamp) {

        System.out.println("\n📥 [КОНТРОЛЛЕР] Запрос на скачивание сертификата. Предмет ID: " + subjectId);

        try {
            String currentUsername = getCurrentUsername();
            System.out.println("👤 [КОНТРОЛЛЕР] Извлечен username: " + currentUsername);

            User user = userRepository.findByUsername(currentUsername)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден в БД по username: " + currentUsername));

            Subject subject = subjectRepository.findById(subjectId)
                    .orElseThrow(() -> new RuntimeException("Предмет не найден в БД по ID: " + subjectId));

            UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                    .orElseThrow(() -> new RuntimeException("Запись о прогрессе не найдена для UserID: " + user.getId() + ", SubjectID: " + subjectId));

            if (!progress.isCompleted()) {
                System.out.println("⚠️ [КОНТРОЛЛЕР] Отклонено: Пользователь не завершил курс.");
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Вы не набрали проходной балл для получения сертификата.".getBytes());
            }

            System.out.println("🔄 [КОНТРОЛЛЕР] Передаем управление в CertificateService...");
            // Сервис внутри себя использует VERIFY_URL = "https://db.orleu-edu.kz/Certificate/MyCertificate" для QR-кода
            byte[] pdfBytes = certificateService.generateCertificatePdf(user, subject, lang, useStamp);

            System.out.println("🟢 [КОНТРОЛЛЕР] PDF успешно сгенерирован. Отправляем в Response.");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.builder("attachment")
                    .filename("Certificate_" + subjectId + ".pdf")
                    .build());

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);

        } catch (Exception e) {
            System.err.println("❌ [ОШИБКА В КОНТРОЛЛЕРЕ СЕРТИФИКАТОВ]: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(("Ошибка при генерации документа: " + e.getMessage()).getBytes());
        }
    }

    @GetMapping("/download/{subjectId}/appendix")
    public ResponseEntity<byte[]> downloadAppendix(
            @PathVariable Long subjectId,
            @RequestParam(defaultValue = "true") boolean useStamp) {

        System.out.println("\n📥 [КОНТРОЛЛЕР] Запрос на скачивание ПРИЛОЖЕНИЯ. Предмет ID: " + subjectId);

        try {
            String currentUsername = getCurrentUsername();
            System.out.println("👤 [КОНТРОЛЛЕР ПРИЛОЖЕНИЙ] Извлечен username: " + currentUsername);

            User user = userRepository.findByUsername(currentUsername)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            // Нам обязательно нужен объект Subject, чтобы передать его в обновленный CertificateService
            Subject subject = subjectRepository.findById(subjectId)
                    .orElseThrow(() -> new RuntimeException("Предмет не найден в БД по ID: " + subjectId));

            UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
                    .orElseThrow(() -> new RuntimeException("Данные о прохождении курса не найдены"));

            if (!progress.isCompleted()) {
                System.out.println("⚠️ [КОНТРОЛЛЕР] Отклонено скачивание приложения: курс не завершен.");
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Приложение недоступно: курс не завершен.".getBytes());
            }

            System.out.println("🔄 [КОНТРОЛЛЕР] Передаем управление в CertificateService для Приложения...");

            // ИСПРАВЛЕНИЕ: Передаем subject третьим аргументом, как теперь требует CertificateService
            byte[] appendixBytes = certificateService.generateAppendixPdf(user, subject, useStamp);

            System.out.println("🟢 [КОНТРОЛЛЕР] Приложение сгенерировано. Отправляем в Response.");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.builder("attachment")
                    .filename("Appendix_Subject_" + subjectId + ".pdf")
                    .build());

            return new ResponseEntity<>(appendixBytes, headers, HttpStatus.OK);

        } catch (Exception e) {
            System.err.println("❌ [ОШИБКА В КОНТРОЛЛЕРЕ ПРИЛОЖЕНИЙ]: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(("Ошибка при генерации приложения: " + e.getMessage()).getBytes());
        }
    }

}
