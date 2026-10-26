package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.student.DashboardSummaryDTO;
import com.centernit.webportal.dto.student.EducationDocumentDTO;
import com.centernit.webportal.dto.student.NotificationDTO;
import com.centernit.webportal.dto.student.ProfileDTO;
import com.centernit.webportal.dto.student.UpdateProfileRequest;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.NotificationService;
import com.centernit.webportal.service.ProfileService;
import com.centernit.webportal.service.StudentDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Личный кабинет: главная, анкета, документы, уведомления. */
@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentAccountController {

    private final StudentDashboardService dashboardService;
    private final ProfileService profileService;
    private final NotificationService notificationService;
    private final CurrentUserService currentUser;

    @GetMapping("/dashboard-summary")
    public DashboardSummaryDTO summary(Language lang) {
        return dashboardService.summary(currentUser.getCurrentUser(), lang);
    }

    // ------------------------------------------------------------ анкета

    @GetMapping("/profile")
    public ProfileDTO profile() {
        return profileService.get(currentUser.getCurrentUser());
    }

    @PutMapping("/profile")
    public ProfileDTO updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return profileService.update(currentUser.getCurrentUser(), request);
    }

    @PostMapping(value = "/profile/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EducationDocumentDTO uploadDocument(@RequestPart("file") MultipartFile file) {
        return profileService.uploadDocument(currentUser.getCurrentUser(), file);
    }

    @DeleteMapping("/profile/documents/{id}")
    public MessageResponse deleteDocument(@PathVariable Long id) {
        profileService.deleteDocument(currentUser.getCurrentUser(), id);
        return MessageResponse.of("Документ удалён");
    }

    @GetMapping("/profile/documents/{id}")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long id) {
        ProfileService.DocumentFile file = profileService.openOwnDocument(currentUser.getCurrentUser(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.getName(), StandardCharsets.UTF_8).build().toString())
                .body(file.getResource());
    }

    // ------------------------------------------------------------ уведомления

    @GetMapping("/notifications")
    public List<NotificationDTO> notifications() {
        return notificationService.latest(currentUser.getCurrentUser());
    }

    @GetMapping("/notifications/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", notificationService.unreadCount(currentUser.getCurrentUser()));
    }

    @PostMapping("/notifications/{id}/read")
    public MessageResponse markRead(@PathVariable Long id) {
        notificationService.markRead(currentUser.getCurrentUser(), id);
        return MessageResponse.of("OK");
    }

    @PostMapping("/notifications/read-all")
    public MessageResponse markAllRead() {
        notificationService.markAllRead(currentUser.getCurrentUser());
        return MessageResponse.of("OK");
    }
}
