package com.centernit.webportal.dto;

import com.centernit.webportal.model.*;
import java.util.stream.Collectors;

public class DtoMapper {

    public static UserDTO toUserDto(User user) {
        if (user == null) return null;
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setFullName(user.getFullName());
        dto.setPhoneNumber(user.getPhoneNumber());
        dto.setRoles(user.getRoles().stream().map(Enum::name).collect(Collectors.toSet()));
        return dto;
    }

    public static LessonDTO toLessonDto(Lesson lesson) {
        if (lesson == null) return null;
        LessonDTO dto = new LessonDTO();
        dto.setId(lesson.getId());
        dto.setTitle(lesson.getTitle());
        dto.setStepOrder(lesson.getStepOrder());
        dto.setTextMaterial(lesson.getTextMaterial());
        if (lesson.getSubject() != null) {
            dto.setSubjectId(lesson.getSubject().getId());
            dto.setSubjectTitle(lesson.getSubject().getTitle());
        }
        return dto;
    }

    public static SubjectDTO toSubjectDto(Subject subject, boolean includeLessons, java.util.List<Lesson> lessons) {
        if (subject == null) return null;
        SubjectDTO dto = new SubjectDTO();
        dto.setId(subject.getId());
        dto.setTitle(subject.getTitle());
        dto.setDescription(subject.getDescription());

        if (includeLessons && lessons != null) {
            dto.setLessons(lessons.stream().map(DtoMapper::toLessonDto).collect(Collectors.toList()));
        }
        return dto;
    }

    public static QuizAnswerDTO toAnswerDto(QuizAnswer answer) {
        if (answer == null) return null;
        QuizAnswerDTO dto = new QuizAnswerDTO();
        dto.setId(answer.getId());
        dto.setAnswerText(answer.getAnswerText());
        return dto;
    }

    public static QuizQuestionDTO toQuestionDto(QuizQuestion question) {
        if (question == null) return null;
        QuizQuestionDTO dto = new QuizQuestionDTO();
        dto.setId(question.getId());
        dto.setQuestionText(question.getQuestionText());
        if (question.getSubject() != null) {
            dto.setSubjectId(question.getSubject().getId());
        }
        if (question.getAnswers() != null) {
            dto.setAnswers(question.getAnswers().stream().map(DtoMapper::toAnswerDto).collect(Collectors.toList()));
        }
        return dto;
    }
}
