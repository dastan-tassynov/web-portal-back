package com.centernit.webportal.controller;

import com.centernit.webportal.model.Certificate;
import com.centernit.webportal.repository.CertificateRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/public/verify")
//@CrossOrigin(origins = "http://localhost:4200")
public class PublicVerifyController {
    private final CertificateRepository certificateRepository;

    public PublicVerifyController(CertificateRepository certificateRepository) {
        this.certificateRepository = certificateRepository;
    }

    /**
     * Поиск сертификата по внутреннему UUID qPortal.
     * Используется для ручной проверки на страницах веб-портала.
     */
    @GetMapping("/certificate/{uuid}")
    public ResponseEntity<?> verifyCertificate(@PathVariable String uuid) {
        System.out.println("🔍 [ПУБЛИЧНЫЙ КОНТРОЛЛЕР] Запрос внутренней верификации для UUID: " + uuid);

        return certificateRepository.findByUuid(uuid)
                .map(cert -> {
                    System.out.println("🟢 [ПУБЛИЧНЫЙ КОНТРОЛЛЕР] Документ найден в локальной БД. Номер: " + cert.getCertificateNumber());
                    Map<String, Object> response = new HashMap<>();
                    response.put("status", "VALID");
                    response.put("message", "Сертификат подлинный и зарегистрирован в локальном реестре qPortal");
                    response.put("certificateNumber", cert.getCertificateNumber());
                    response.put("studentName", cert.getUser().getFullName());
                    response.put("subjectTitle", cert.getSubject().getTitle());
                    return ResponseEntity.ok(response);
                })
                .orElseGet(() -> {
                    System.out.println("❌ [ПУБЛИЧНЫЙ КОНТРОЛЛЕР] Сертификат с UUID " + uuid + " не найден.");
                    return ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(Map.of("status", "INVALID", "message", "Внимание! Документ с данным кодом не найден в системе Центра NIT."));
                });
    }
}
