package com.centernit.webportal.dto.support;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Getter
@Setter
public class AnnouncementRequest {
    @NotBlank
    @Size(max = 500)
    private String text;
}
