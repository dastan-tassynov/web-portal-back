package com.centernit.webportal.dto.orleu;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Утверждённая образовательная программа из /op — её код ставится курсу. */
@Getter
@AllArgsConstructor
public class OrleuProgramDTO {
    private final String code;
    private final String name;
    private final String subject;
    private final boolean enabled;
}
