package com.centernit.webportal.controller;

import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.orleu.OrleuCertificateDTO;
import com.centernit.webportal.dto.orleu.OrleuExchangeDTO;
import com.centernit.webportal.dto.orleu.OrleuOverviewDTO;
import com.centernit.webportal.dto.orleu.OrleuProgramDTO;
import com.centernit.webportal.service.OrleuAdminService;
import com.centernit.webportal.service.OrleuProgramService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Интеграция с реестром (LMS) Өрлеу — для администраторов. */
@RestController
@RequestMapping("/api/admin/orleu")
@RequiredArgsConstructor
public class AdminOrleuController {

    private final OrleuAdminService orleuAdminService;

    @GetMapping
    public OrleuOverviewDTO overview() {
        return orleuAdminService.overview();
    }

    @PostMapping("/certificates/{id}/resend")
    public OrleuCertificateDTO resend(@PathVariable Long id) {
        return orleuAdminService.resend(id);
    }

    /** Что отправили в Өрлеу по сертификату и что он ответил. */
    @GetMapping("/certificates/{id}/exchanges")
    public List<OrleuExchangeDTO> exchanges(@PathVariable Long id) {
        return orleuAdminService.exchanges(id);
    }

        @GetMapping("/ping")
    public List<String> ping() {
        return orleuAdminService.ping();
    }

    @GetMapping("/programs")
    public List<OrleuProgramDTO> programs() {
        return orleuAdminService.programs();
    }

    @PostMapping("/programs/sync")
    public MessageResponse syncPrograms() {
        OrleuProgramService.SyncResult result = orleuAdminService.syncPrograms();
        return MessageResponse.of("Программ из Өрлеу: " + result.getPrograms()
                + (result.getCoursesCreated() > 0 ? ". Новых курсов в каталоге: " + result.getCoursesCreated() : ". Новых курсов нет"));
    }
}
