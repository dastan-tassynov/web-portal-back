package com.centernit.webportal.dto.contest;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class AdminContestDTO {
    private final Long id;
    private final String titleRu;
    private final String titleKz;
    private final String descriptionRu;
    private final String descriptionKz;
    private final BigDecimal price;
    private final String materialsEmail;
    private final boolean active;
    private final long entriesCount;
    private final List<Nomination> nominations;

    @Getter
    @AllArgsConstructor
    public static class Nomination {
        private final Long id;
        private final String titleRu;
        private final String titleKz;
        private final long entriesCount;
    }
}
