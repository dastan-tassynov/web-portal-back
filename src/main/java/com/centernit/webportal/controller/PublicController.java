package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.course.AdvertisementDTO;
import com.centernit.webportal.dto.course.CertificateVerificationResponse;
import com.centernit.webportal.dto.course.ContactRequestDTO;
import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.course.PublicStatsDTO;
import com.centernit.webportal.service.PublicSiteService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import com.centernit.webportal.dto.course.PublicCourseDTO;
import com.centernit.webportal.service.AdvertisementService;
import com.centernit.webportal.service.CertificateService;
import com.centernit.webportal.service.CourseCatalogService;
import com.centernit.webportal.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Открытая часть API: доступна без авторизации. */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final AdvertisementService advertisementService;
    private final DocumentService documentService;
    private final CertificateService certificateService;
    private final CourseCatalogService catalogService;
    private final PublicSiteService publicSiteService;

    @GetMapping("/stats")
    public ResponseEntity<PublicStatsDTO> stats() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePublic())
                .body(publicSiteService.stats());
    }

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse contact(@Valid @RequestBody ContactRequestDTO request, HttpServletRequest http) {
        publicSiteService.submitContactRequest(request, http.getRemoteAddr());
        return MessageResponse.of("Заявка отправлена. Мы свяжемся с вами.");
    }

    /** Без кэша в браузере: администратор добавил/скрыл курс — каталог сразу актуален (и язык не путается). */
    @GetMapping("/courses")
    public ResponseEntity<List<PublicCourseDTO>> courses(Language lang) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .body(catalogService.getPublicCatalog(lang));
    }

    @GetMapping("/advertisements/active")
    public List<AdvertisementDTO> activeAdvertisements() {
        return advertisementService.getActive();
    }

    @GetMapping("/documents/{id}")
    public ResponseEntity<Resource> document(@PathVariable String id) {
        File file = documentService.getPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(file.getName()).build().toString())
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .body(new FileSystemResource(file));
    }

    /** Проверка подлинности сертификата: номер с документа (№ 10123) или код из ссылки. */
    @GetMapping("/verify/certificate/{code}")
    public CertificateVerificationResponse verifyCertificate(@PathVariable String code) {
        return certificateService.verify(code);
    }
}
