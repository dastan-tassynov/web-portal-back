package com.centernit.webportal.controller;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.contest.AdminContestDTO;
import com.centernit.webportal.dto.contest.ContestDTO;
import com.centernit.webportal.dto.contest.ContestEntryAdminDTO;
import com.centernit.webportal.dto.contest.ContestRequest;
import com.centernit.webportal.dto.contest.MyContestEntryDTO;
import com.centernit.webportal.dto.payment.OrderDTO;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.ContestService;
import com.centernit.webportal.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/** Конкурсы: публичная витрина, участие студента, управление в админке. */
@RestController
@RequiredArgsConstructor
public class ContestController {

    private final ContestService contestService;
    private final PaymentService paymentService;
    private final CurrentUserService currentUser;

    // ------------------------------------------------------------------ сайт

    @GetMapping("/api/public/contests")
    public List<ContestDTO> active(Language lang) {
        return contestService.active(lang, currentUser.findCurrentUser());
    }

    @GetMapping("/api/public/contests/{id}")
    public ContestDTO get(@PathVariable Long id, Language lang) {
        return contestService.get(id, lang, currentUser.findCurrentUser());
    }

    // ------------------------------------------------------------------ кабинет

    @GetMapping("/api/student/contests/mine")
    public List<MyContestEntryDTO> mine(Language lang) {
        return contestService.mine(currentUser.getCurrentUser(), lang);
    }

    /** Заказ на участие в номинации; дальше — обычная оплата заказа. */
    @PostMapping("/api/student/contests/nominations/{nominationId}/order")
    public OrderDTO order(@PathVariable Long nominationId, Language lang) {
        return paymentService.createContestOrder(currentUser.getCurrentUser(), nominationId, lang);
    }

    // ------------------------------------------------------------------ админка

    @GetMapping("/api/admin/contests")
    public List<AdminContestDTO> adminList() {
        return contestService.adminList();
    }

    @PostMapping("/api/admin/contests")
    public AdminContestDTO create(@Valid @RequestBody ContestRequest request) {
        return contestService.create(request);
    }

    @PutMapping("/api/admin/contests/{id}")
    public AdminContestDTO update(@PathVariable Long id, @Valid @RequestBody ContestRequest request) {
        return contestService.update(id, request);
    }

    @DeleteMapping("/api/admin/contests/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contestService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/contests/{id}/entries")
    public List<ContestEntryAdminDTO> entries(@PathVariable Long id) {
        return contestService.entries(id);
    }
}
