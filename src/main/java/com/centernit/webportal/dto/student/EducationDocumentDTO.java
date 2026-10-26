package com.centernit.webportal.dto.student;

import com.centernit.webportal.model.EducationDocument;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class EducationDocumentDTO {
    private final Long id;
    private final String name;
    private final long sizeBytes;
    private final LocalDateTime uploadedAt;

    public static EducationDocumentDTO from(EducationDocument d) {
        return new EducationDocumentDTO(d.getId(), d.getDisplayName(), d.getSizeBytes(), d.getUploadedAt());
    }
}
