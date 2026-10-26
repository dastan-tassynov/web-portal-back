package com.centernit.webportal.dto.student;

import com.centernit.webportal.model.Notification;
import com.centernit.webportal.model.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class NotificationDTO {
    private final Long id;
    private final NotificationType type;
    private final String param;
    private final String link;
    private final LocalDateTime createdAt;
    private final boolean read;

    public static NotificationDTO from(Notification n) {
        return new NotificationDTO(n.getId(), n.getType(), n.getParam(), n.getLink(), n.getCreatedAt(), n.getReadAt() != null);
    }
}
