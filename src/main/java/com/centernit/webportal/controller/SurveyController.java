package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.survey.SubmitSurveyRequest;
import com.centernit.webportal.dto.survey.SurveyDTO;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.SurveyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** Анкета слушателя. */
@RestController
@RequiredArgsConstructor
public class SurveyController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final SurveyService surveyService;
    private final CurrentUserService currentUser;

    @GetMapping("/api/student/survey")
    public SurveyDTO get(Language lang) {
        return surveyService.get(currentUser.getCurrentUser(), lang);
    }

    @PutMapping("/api/student/survey")
    public SurveyDTO submit(@Valid @RequestBody SubmitSurveyRequest request, Language lang) {
        return surveyService.submit(currentUser.getCurrentUser(), request, lang);
    }

    @GetMapping("/api/admin/reports/survey")
    public ResponseEntity<byte[]> report() {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("Survey.xlsx").build().toString())
                .body(surveyService.report());
    }
}
