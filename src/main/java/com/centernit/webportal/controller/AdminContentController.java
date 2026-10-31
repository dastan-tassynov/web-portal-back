package com.centernit.webportal.controller;

import com.centernit.webportal.dto.admin.ScheduleRequest;
import com.centernit.webportal.dto.course.ScheduleItemDTO;
import com.centernit.webportal.service.CourseScheduleService;

import com.centernit.webportal.dto.admin.AdminDirectionDTO;
import com.centernit.webportal.dto.admin.DirectionRequest;
import com.centernit.webportal.dto.admin.SubjectDetailsDTO;
import com.centernit.webportal.dto.admin.SubjectDetailsRequest;
import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.content.AdminFaqDTO;
import com.centernit.webportal.dto.content.AdminNewsDTO;
import com.centernit.webportal.dto.content.ApplicationDTO;
import com.centernit.webportal.dto.content.ApplicationDecisionRequest;
import com.centernit.webportal.dto.content.SiteSettingsDTO;
import com.centernit.webportal.dto.student.EducationDocumentDTO;
import com.centernit.webportal.model.ApplicationType;
import com.centernit.webportal.service.ApplicationService;
import com.centernit.webportal.service.ContentService;
import com.centernit.webportal.service.CourseDetailsService;
import com.centernit.webportal.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Админка: каталог (направления, детали курса), новости, FAQ, заявки, настройки, документы пользователей. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
@RequiredArgsConstructor
public class AdminContentController {

    private final CourseDetailsService courseDetailsService;
    private final CourseScheduleService scheduleService;
    private final ContentService contentService;
    private final ApplicationService applicationService;
    private final ProfileService profileService;

    // ------------------------------------------------------------ направления

    @GetMapping("/directions")
    public List<AdminDirectionDTO> directions() {
        return courseDetailsService.adminDirections();
    }

    @PostMapping("/directions")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminDirectionDTO createDirection(@Valid @RequestBody DirectionRequest request) {
        return courseDetailsService.saveDirection(null, request);
    }

    @PutMapping("/directions/{id}")
    public AdminDirectionDTO updateDirection(@PathVariable Long id, @Valid @RequestBody DirectionRequest request) {
        return courseDetailsService.saveDirection(id, request);
    }

    @DeleteMapping("/directions/{id}")
    public MessageResponse deleteDirection(@PathVariable Long id) {
        courseDetailsService.deleteDirection(id);
        return MessageResponse.of("Направление удалено");
    }

    // ------------------------------------------------------------ детали курса

    @GetMapping("/courses/subjects/{id}/details")
    public SubjectDetailsDTO subjectDetails(@PathVariable Long id) {
        return courseDetailsService.subjectDetails(id);
    }

    @PutMapping("/courses/subjects/{id}/details")
    public SubjectDetailsDTO updateSubjectDetails(@PathVariable Long id, @Valid @RequestBody SubjectDetailsRequest request) {
        return courseDetailsService.updateSubjectDetails(id, request);
    }

    /** Расписание учебных занятий курса (п. 24.3 Правил). */
    @GetMapping("/courses/subjects/{id}/schedule")
    public List<ScheduleItemDTO> schedule(@PathVariable Long id) {
        return scheduleService.adminSchedule(id);
    }

    @PutMapping("/courses/subjects/{id}/schedule")
    public List<ScheduleItemDTO> saveSchedule(@PathVariable Long id, @Valid @RequestBody ScheduleRequest request) {
        return scheduleService.replaceSchedule(id, request.getItems());
    }

    @PostMapping(value = "/courses/subjects/{id}/plan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MessageResponse uploadPlan(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        courseDetailsService.uploadPlan(id, file);
        return MessageResponse.of("План курса загружен");
    }

    @DeleteMapping("/courses/subjects/{id}/plan")
    public MessageResponse deletePlan(@PathVariable Long id) {
        courseDetailsService.deletePlan(id);
        return MessageResponse.of("План курса удалён");
    }

    // ------------------------------------------------------------ новости

    @GetMapping("/news")
    public List<AdminNewsDTO> news() {
        return contentService.adminNews();
    }

    @PostMapping("/news")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminNewsDTO createNews(@Valid @RequestBody AdminNewsDTO request) {
        return contentService.saveNews(null, request);
    }

    @PutMapping("/news/{id}")
    public AdminNewsDTO updateNews(@PathVariable Long id, @Valid @RequestBody AdminNewsDTO request) {
        return contentService.saveNews(id, request);
    }

    @PostMapping(value = "/news/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AdminNewsDTO uploadNewsImage(@PathVariable Long id, @RequestPart("image") MultipartFile image) {
        return contentService.uploadNewsImage(id, image);
    }

    @DeleteMapping("/news/{id}")
    public MessageResponse deleteNews(@PathVariable Long id) {
        contentService.deleteNews(id);
        return MessageResponse.of("Новость удалена");
    }

    // ------------------------------------------------------------ FAQ

    @GetMapping("/faq")
    public List<AdminFaqDTO> faq() {
        return contentService.adminFaq();
    }

    @PostMapping("/faq")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminFaqDTO createFaq(@Valid @RequestBody AdminFaqDTO request) {
        return contentService.saveFaq(null, request);
    }

    @PutMapping("/faq/{id}")
    public AdminFaqDTO updateFaq(@PathVariable Long id, @Valid @RequestBody AdminFaqDTO request) {
        return contentService.saveFaq(id, request);
    }

    @DeleteMapping("/faq/{id}")
    public MessageResponse deleteFaq(@PathVariable Long id) {
        contentService.deleteFaq(id);
        return MessageResponse.of("Вопрос удалён");
    }

    // ------------------------------------------------------------ заявки и настройки

    @GetMapping("/applications")
    public List<ApplicationDTO> applications(@RequestParam ApplicationType type) {
        return applicationService.byType(type);
    }

    @PutMapping("/applications/{id}/decision")
    public ApplicationDTO decide(@PathVariable Long id, @Valid @RequestBody ApplicationDecisionRequest request) {
        return applicationService.decide(id, request.getStatus(), request.getComment());
    }

    @PutMapping("/settings")
    public SiteSettingsDTO updateSettings(@RequestBody SiteSettingsDTO request) {
        return applicationService.updateSettings(request);
    }

    // ------------------------------------------------------------ документы пользователей

    @GetMapping("/users/{userId}/documents")
    public List<EducationDocumentDTO> userDocuments(@PathVariable Long userId) {
        return profileService.documentsOf(userId);
    }

    @GetMapping("/documents/{id}")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long id) {
        ProfileService.DocumentFile file = profileService.openAnyDocument(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.getName(), StandardCharsets.UTF_8).build().toString())
                .body(file.getResource());
    }
}
