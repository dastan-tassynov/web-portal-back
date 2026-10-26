package com.centernit.webportal.controller;

import com.centernit.webportal.dto.content.ApplicationDTO;
import com.centernit.webportal.dto.content.CreateApplicationRequest;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.ApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/** Заявки пользователя: в рабочие группы и в лекторы. */
@RestController
@RequestMapping("/api/student/applications")
@RequiredArgsConstructor
public class StudentApplicationController {

    private final ApplicationService applicationService;
    private final CurrentUserService currentUser;

    @GetMapping
    public List<ApplicationDTO> mine() {
        return applicationService.mine(currentUser.getCurrentUser());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationDTO submit(@Valid @RequestBody CreateApplicationRequest request) {
        return applicationService.submit(currentUser.getCurrentUser(), request);
    }
}
