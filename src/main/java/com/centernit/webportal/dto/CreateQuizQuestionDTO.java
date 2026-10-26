package com.centernit.webportal.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreateQuizQuestionDTO {
    private String language;

    private String questionText;

    private List<CreateQuizAnswerDTO> answers;
}
