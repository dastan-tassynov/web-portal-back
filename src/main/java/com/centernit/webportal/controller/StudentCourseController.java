package com.centernit.webportal.controller;

import com.centernit.webportal.dto.course.CourseSupportDTO;
import com.centernit.webportal.service.CourseScheduleService;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.dto.course.CourseLessonsResponse;
import com.centernit.webportal.dto.course.LessonCompleteResponse;
import com.centernit.webportal.dto.course.SubjectGroupDTO;
import com.centernit.webportal.dto.course.SubjectShortDTO;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.CourseCatalogService;
import com.centernit.webportal.service.ProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/student/courses")
@RequiredArgsConstructor
public class StudentCourseController {

    private final CourseCatalogService catalogService;
    private final ProgressService progressService;
    private final CurrentUserService currentUser;
    private final CourseScheduleService scheduleService;

    @GetMapping("/subjects")
    public List<SubjectShortDTO> getSubjects(@RequestParam(defaultValue = "false") boolean purchasedOnly,
                                             Language lang) {
        return catalogService.getSubjects(currentUser.getCurrentUser(), purchasedOnly, lang);
    }

    @GetMapping("/dashboard-groups")
    public List<SubjectGroupDTO> getDashboardGroups(@RequestParam(defaultValue = "false") boolean purchasedOnly,
                                                    Language lang) {
        return catalogService.getDashboardGroups(currentUser.getCurrentUser(), purchasedOnly, lang);
    }

    @GetMapping("/subjects/{subjectId}/lessons")
    public CourseLessonsResponse getLessons(@PathVariable Long subjectId, Language lang) {
        return catalogService.getLessons(currentUser.getCurrentUser(), subjectId, lang);
    }

    /** Расписание занятий и посткурсовое сопровождение (открывается после сдачи курса). */
    @GetMapping("/subjects/{subjectId}/support")
    public CourseSupportDTO support(@PathVariable Long subjectId) {
        return scheduleService.support(currentUser.getCurrentUser(), subjectId);
    }

    @PostMapping("/lessons/{lessonId}/complete")
    public LessonCompleteResponse completeLesson(@PathVariable Long lessonId) {
        return progressService.completeLesson(currentUser.getCurrentUser(), lessonId);
    }
}
