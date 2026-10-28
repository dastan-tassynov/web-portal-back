package com.centernit.webportal.dto.support;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;

@Getter
@Setter
public class DecisionRequest {
    private boolean approved;
    @Size(max = 1000)
    private String comment;
}
