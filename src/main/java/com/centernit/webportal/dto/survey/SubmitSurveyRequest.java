package com.centernit.webportal.dto.survey;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class SubmitSurveyRequest {
    @AssertTrue(message = "Нужно согласие с пользовательским соглашением")
    private boolean agreement;
    @NotNull
    private Map<String, String> answers = new HashMap<>();
}
