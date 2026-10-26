package com.centernit.webportal.dto;

import lombok.Data;

import java.util.List;

@Data
public class QuizQuestionDTO {
    private Long id;
    private String questionText;
    private Long subjectId;
    private List<QuizAnswerDTO> answers;
}
