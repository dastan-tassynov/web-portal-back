package com.centernit.webportal.controller;

import com.centernit.webportal.dto.course.ProgressResponse;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.ProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.constraints.Min;

@Validated
@RestController
@RequestMapping("/api/student/progress")
@RequiredArgsConstructor
public class StudentProgressController {

    private final ProgressService progressService;
    private final CurrentUserService currentUser;

    @GetMapping("/{courseId}")
    public ProgressResponse getProgress(@PathVariable Long courseId) {
        return progressService.getProgress(currentUser.getCurrentUser(), courseId);
    }

    @PostMapping("/{courseId}/step/{stepNumber}")
    public ProgressResponse advance(@PathVariable Long courseId, @PathVariable @Min(1) int stepNumber) {
        return progressService.advanceToStep(currentUser.getCurrentUser(), courseId, stepNumber);
    }
}
