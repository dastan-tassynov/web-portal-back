package com.centernit.webportal.dto.support;

import com.centernit.webportal.model.ApplicationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class NameChangeDTO {
    private final Long id;
    private final Long userId;
    private final String email;
    private final String iin;
    private final String oldFullName;
    private final String newFullName;
    private final ApplicationStatus status;
    private final LocalDateTime createdAt;
}
