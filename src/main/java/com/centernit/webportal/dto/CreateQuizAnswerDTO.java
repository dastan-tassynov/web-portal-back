package com.centernit.webportal.dto;

import lombok.Data;

@Data
public class CreateQuizAnswerDTO {
    private String answerText;

    private boolean correct;
}
