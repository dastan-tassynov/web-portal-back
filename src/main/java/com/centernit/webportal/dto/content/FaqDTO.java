package com.centernit.webportal.dto.content;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class FaqDTO {
    private final Long id;
    private final String question;
    private final String answer;
}
