package com.centernit.webportal.dto.quiz;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class QuizQuestionDTO {
    private final Long id;
    private final String questionText;
    private final List<QuizAnswerDTO> answers;
}
