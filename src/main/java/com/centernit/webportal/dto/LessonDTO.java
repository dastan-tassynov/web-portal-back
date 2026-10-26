package com.centernit.webportal.dto;
import lombok.Data;

@Data
public class LessonDTO {
    private Long id;
    private String title;
    private Integer stepOrder;
    private Long subjectId;
    private String subjectTitle;
    private String textMaterial;
}
