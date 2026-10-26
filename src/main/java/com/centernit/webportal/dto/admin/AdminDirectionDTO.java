package com.centernit.webportal.dto.admin;

import com.centernit.webportal.model.Direction;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AdminDirectionDTO {
    private final Long id;
    private final String titleRu;
    private final String titleKz;
    private final String icon;
    private final int sortOrder;
    private final long courseCount;

    public static AdminDirectionDTO from(Direction d, long courseCount) {
        return new AdminDirectionDTO(d.getId(), d.getTitleRu(), d.getTitleKz(), d.getIcon(), d.getSortOrder(), courseCount);
    }
}
