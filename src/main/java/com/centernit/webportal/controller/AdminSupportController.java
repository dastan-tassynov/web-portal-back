package com.centernit.webportal.controller;

import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.support.AnnouncementRequest;
import com.centernit.webportal.dto.support.DecisionRequest;
import com.centernit.webportal.dto.support.NameChangeDTO;
import com.centernit.webportal.dto.support.QuizLockedDTO;
import com.centernit.webportal.dto.support.StudentAdminDTO;
import com.centernit.webportal.dto.support.UpdateStudentRequest;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.AdminSupportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/** Поддержка слушателей (ADMIN и SUPERADMIN). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminSupportController {

    private final AdminSupportService supportService;
    private final CurrentUserService currentUser;

    @GetMapping("/students")
    public List<StudentAdminDTO> search(@RequestParam("q") String query) {
        return supportService.search(query);
    }

    @GetMapping("/students/{userId}")
    public StudentAdminDTO get(@PathVariable Long userId) {
        return supportService.get(userId);
    }

    @PutMapping("/students/{userId}")
    public StudentAdminDTO update(@PathVariable Long userId, @Valid @RequestBody UpdateStudentRequest request) {
        return supportService.update(currentUser.getCurrentUser(), userId, request);
    }

    @PostMapping("/students/{userId}/courses/{subjectId}")
    public StudentAdminDTO grant(@PathVariable Long userId, @PathVariable Long subjectId) {
        return supportService.grantCourse(currentUser.getCurrentUser(), userId, subjectId);
    }

    @DeleteMapping("/students/{userId}/courses/{subjectId}")
    public StudentAdminDTO revoke(@PathVariable Long userId, @PathVariable Long subjectId) {
        return supportService.revokeCourse(currentUser.getCurrentUser(), userId, subjectId);
    }

    @GetMapping("/students/quiz-locked")
    public List<QuizLockedDTO> quizLocked() {
        return supportService.quizLocked();
    }

    @PostMapping("/students/{userId}/courses/{subjectId}/unlock-quiz")
    public StudentAdminDTO unlockQuiz(@PathVariable Long userId, @PathVariable Long subjectId) {
        return supportService.unlockQuiz(currentUser.getCurrentUser(), userId, subjectId);
    }

    @GetMapping("/name-changes")
    public List<NameChangeDTO> nameChanges() {
        return supportService.pendingNameChanges();
    }

    @PostMapping("/name-changes/{id}/decision")
    public MessageResponse decide(@PathVariable Long id, @Valid @RequestBody DecisionRequest request) {
        supportService.decideNameChange(currentUser.getCurrentUser(), id, request.isApproved(), request.getComment());
        return MessageResponse.of("Готово");
    }

    @PostMapping("/announcements")
    public MessageResponse announce(@Valid @RequestBody AnnouncementRequest request) {
        int count = supportService.announce(currentUser.getCurrentUser(), request.getText());
        return MessageResponse.of("Отправлено пользователям: " + count);
    }
}
