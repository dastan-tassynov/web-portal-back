package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.content.FaqDTO;
import com.centernit.webportal.dto.content.NewsDTO;
import com.centernit.webportal.dto.content.NewsPageDTO;
import com.centernit.webportal.dto.content.SiteSettingsDTO;
import com.centernit.webportal.dto.course.CourseDetailDTO;
import com.centernit.webportal.dto.course.DirectionDTO;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.ApplicationService;
import com.centernit.webportal.service.ContentService;
import com.centernit.webportal.service.CourseDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Публичный каталог, новости, FAQ и настройки сайта. */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicContentController {

    private final CourseDetailsService courseDetailsService;
    private final ContentService contentService;
    private final ApplicationService applicationService;
    private final CurrentUserService currentUser;

    @GetMapping("/directions")
    public List<DirectionDTO> directions(Language lang) {
        return courseDetailsService.publicDirections(lang);
    }

    /** Страница курса. Если запрос с токеном — добавляется прогресс и доступ пользователя. */
    @GetMapping("/courses/{id}")
    public CourseDetailDTO course(@PathVariable Long id, Language lang) {
        return courseDetailsService.courseDetail(id, lang, currentUser.findCurrentUser());
    }

    @GetMapping("/courses/{id}/plan")
    public ResponseEntity<Resource> coursePlan(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("course-plan-" + id + ".pdf").build().toString())
                .body(courseDetailsService.plan(id));
    }

    @GetMapping("/news")
    public NewsPageDTO news(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "9") int size,
                            Language lang) {
        return contentService.newsPage(page, size, lang);
    }

    @GetMapping("/news/{id}")
    public NewsDTO newsItem(@PathVariable Long id, Language lang) {
        return contentService.newsItem(id, lang);
    }

    @GetMapping("/faq")
    public List<FaqDTO> faq(Language lang) {
        return contentService.faq(lang);
    }

    @GetMapping("/settings")
    public SiteSettingsDTO settings() {
        return applicationService.settings();
    }
}
