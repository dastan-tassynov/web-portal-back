package com.centernit.webportal.dto.quiz;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class QuizAttemptResponse {
    private final Long attemptId;
    private final Long subjectId;
    private final int passingScorePercent;
    private final List<QuizQuestionDTO> questions;
}
