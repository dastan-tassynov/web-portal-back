package com.centernit.webportal.dto.contest;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ContestEntryAdminDTO {
    private final Long id;
    private final String nominationTitle;
    private final String participantNumber;
    private final String fullName;
    private final String email;
    private final String phone;
    private final LocalDateTime createdAt;
}
