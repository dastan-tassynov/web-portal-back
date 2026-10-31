package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.CertificateService;
import com.centernit.webportal.dto.course.MyCertificateDTO;
import lombok.RequiredArgsConstructor;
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

@RestController
@RequestMapping("/api/student/certificates")
@RequiredArgsConstructor
public class StudentCertificateController {

    private final CertificateService certificateService;
    private final CurrentUserService currentUser;

    @GetMapping("/download/{subjectId}")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Long subjectId,
                                                      Language lang,
                                                      @RequestParam(defaultValue = "true") boolean useStamp) {
        byte[] pdf = certificateService.generateCertificate(currentUser.getCurrentUser(), subjectId, lang, useStamp);
        return pdf(pdf, "Certificate_" + subjectId + ".pdf");
    }

    @GetMapping
    public List<MyCertificateDTO> myCertificates(Language lang) {
        return certificateService.myCertificates(currentUser.getCurrentUser(), lang);
    }

    @GetMapping("/download/{subjectId}/appendix")
    public ResponseEntity<byte[]> downloadAppendix(@PathVariable Long subjectId,
                                                   Language lang,
                                                   @RequestParam(defaultValue = "true") boolean useStamp) {
        byte[] pdf = certificateService.generateAppendix(currentUser.getCurrentUser(), subjectId, lang, useStamp);
        return pdf(pdf, "Appendix_" + subjectId + ".pdf");
    }

    private static ResponseEntity<byte[]> pdf(byte[] content, String fileName) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .body(content);
    }
}
