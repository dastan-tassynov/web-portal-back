package com.centernit.webportal.controller;

import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.course.ContactRequestDTO;
import com.centernit.webportal.service.PublicSiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Заявки с главной страницы. */
@RestController
@RequestMapping("/api/admin/contact-requests")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
@RequiredArgsConstructor
public class AdminContactController {

    private final PublicSiteService publicSiteService;

    @GetMapping
    public List<ContactRequestDTO> list() {
        return publicSiteService.latestRequests();
    }

    @PutMapping("/{id}/processed")
    public MessageResponse setProcessed(@PathVariable Long id, @RequestParam boolean processed) {
        publicSiteService.setProcessed(id, processed);
        return MessageResponse.of("Статус заявки обновлён");
    }
}
