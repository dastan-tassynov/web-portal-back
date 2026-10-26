package com.centernit.webportal.dto.content;

import com.centernit.webportal.model.ApplicationStatus;
import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class ApplicationDecisionRequest {
    @NotNull
    private ApplicationStatus status;

    @Size(max = 1000)
    private String comment;
}
