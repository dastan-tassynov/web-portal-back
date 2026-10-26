package com.centernit.webportal.dto.content;

import com.centernit.webportal.model.Application;
import com.centernit.webportal.model.ApplicationStatus;
import com.centernit.webportal.model.ApplicationType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ApplicationDTO {
    private final Long id;
    private final ApplicationType type;
    private final String topic;
    private final String message;
    private final ApplicationStatus status;
    private final String adminComment;
    private final LocalDateTime createdAt;
    private final LocalDateTime decidedAt;
    /** Заполняется только для админа. */
    private final Long userId;
    private final String userName;
    private final String userEmail;
    private final String userPhone;
    private final String userPosition;
    private final String userWorkplace;

    public static ApplicationDTO forOwner(Application a) {
        return base(a).build();
    }

    public static ApplicationDTO forAdmin(Application a) {
        return base(a)
                .userId(a.getUser().getId())
                .userName(a.getUser().getFullName())
                .userEmail(a.getUser().getUsername())
                .userPhone(a.getUser().getPhoneNumber())
                .userPosition(a.getUser().getPosition())
                .userWorkplace(a.getUser().getWorkplace())
                .build();
    }

    private static ApplicationDTOBuilder base(Application a) {
        return ApplicationDTO.builder()
                .id(a.getId())
                .type(a.getType())
                .topic(a.getTopic())
                .message(a.getMessage())
                .status(a.getStatus())
                .adminComment(a.getAdminComment())
                .createdAt(a.getCreatedAt())
                .decidedAt(a.getDecidedAt());
    }
}
