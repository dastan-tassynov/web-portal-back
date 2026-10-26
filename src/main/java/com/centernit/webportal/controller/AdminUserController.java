package com.centernit.webportal.controller;

import com.centernit.webportal.dto.admin.ResetPasswordRequest;
import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.common.UserDTO;
import com.centernit.webportal.model.Role;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.AdminReportService;
import com.centernit.webportal.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * Пользователи и отчёты.
 * Раньше эти методы были доступны любому ADMIN — он мог сделать себя SUPERADMIN
 * или сменить пароль суперадмину. Теперь управление пользователями — только SUPERADMIN.
 */
@RestController
@RequestMapping("/api/admin/management")
@RequiredArgsConstructor
public class AdminUserController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final AdminUserService userService;
    private final AdminReportService reportService;
    private final CurrentUserService currentUser;

    @GetMapping("/users")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public List<UserDTO> users() {
        return userService.getAllUsers();
    }

    @PutMapping("/users/{userId}/role")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public UserDTO changeRole(@PathVariable Long userId, @RequestParam Role role) {
        return userService.changeRole(currentUser.getCurrentUser(), userId, role);
    }

    @PutMapping("/users/{userId}/reset-password")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public MessageResponse resetPassword(@PathVariable Long userId, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(currentUser.getCurrentUser(), userId, request.getNewPassword());
        return MessageResponse.of("Пароль изменён");
    }

    @GetMapping("/reports/excel/{subjectId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<byte[]> report(@PathVariable Long subjectId) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("Report_" + subjectId + ".xlsx").build().toString())
                .body(reportService.generateSubjectReport(subjectId));
    }
}
