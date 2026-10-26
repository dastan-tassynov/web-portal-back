package com.centernit.webportal.dto;
import lombok.Data;
import java.util.List;

@Data
public class SubjectDTO {
    private Long id;
    private String title;
    private String description;
    private List<LessonDTO> lessons; // Список уроков без рекурсии
}
