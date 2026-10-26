package com.centernit.webportal.controller;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserCourseProgress;
import com.centernit.webportal.repository.SubjectRepository;
import com.centernit.webportal.repository.UserCourseProgressRepository;
import com.centernit.webportal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/student/progress")
//@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
public class StudentProgressController {
    private final UserCourseProgressRepository progressRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;

    @GetMapping("/{courseId}")
    public ResponseEntity<?> getProgress(@PathVariable Long courseId, Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body("Пользователь не авторизован");
        }

        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(user.getId(), courseId)
                .orElseGet(() -> {
                    UserCourseProgress newProgress = new UserCourseProgress();
                    newProgress.setCurrentStepOrder(1);
                    newProgress.setCompleted(false);
                    return newProgress;
                });

        return ResponseEntity.ok(Map.of(
                "currentStepOrder", progress.getCurrentStepOrder(),
                "isCompleted", progress.isCompleted(),
                "lastScore", progress.getLastScore() != null ? progress.getLastScore() : 0,
                "attemptsCount", progress.getAttemptsCount()
        ));
    }

    @PostMapping("/{courseId}/step/{stepNumber}")
    public ResponseEntity<?> updateProgress(
            @PathVariable Long courseId,
            @PathVariable Integer stepNumber,
            Principal principal) {

        if (principal == null) {
            return ResponseEntity.status(401).body("Пользователь не авторизован");
        }

        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        UserCourseProgress progress = progressRepository.findByUserIdAndSubjectId(user.getId(), courseId)
                .orElseGet(() -> {
                    Subject subject = subjectRepository.findById(courseId)
                            .orElseThrow(() -> new RuntimeException("Subject not found"));
                    UserCourseProgress newProgress = new UserCourseProgress();
                    newProgress.setUser(user);
                    newProgress.setSubject(subject);
                    newProgress.setCompleted(false);
                    return newProgress;
                });

        progress.setCurrentStepOrder(stepNumber);
        progressRepository.save(progress);

        return ResponseEntity.ok(Map.of("success", true, "updatedStep", stepNumber));
    }
}
