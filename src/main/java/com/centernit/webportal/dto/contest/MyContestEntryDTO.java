package com.centernit.webportal.dto.contest;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class MyContestEntryDTO {
    private final Long id;
    private final Long contestId;
    private final String contestTitle;
    private final String nominationTitle;
    private final String participantNumber;
    private final String materialsEmail;
    private final LocalDateTime createdAt;
}
