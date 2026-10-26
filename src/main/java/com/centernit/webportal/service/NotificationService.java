package com.centernit.webportal.service;

import com.centernit.webportal.dto.student.NotificationDTO;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Notification;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final Clock clock;

    @Transactional
    public void notify(User user, NotificationType type, String param, String link) {
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setParam(param != null && param.length() > 500 ? param.substring(0, 500) : param);
        n.setLink(link);
        n.setCreatedAt(LocalDateTime.now(clock));
        repository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationDTO> latest(User user) {
        return repository.findTop50ByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(NotificationDTO::from).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long unreadCount(User user) {
        return repository.countByUserIdAndReadAtIsNull(user.getId());
    }

    @Transactional
    public void markRead(User user, Long id) {
        Notification n = repository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new NotFoundException("Уведомление не найдено"));
        if (n.getReadAt() == null) {
            n.setReadAt(LocalDateTime.now(clock));
        }
    }

    @Transactional
    public void markAllRead(User user) {
        repository.markAllRead(user.getId(), LocalDateTime.now(clock));
    }
}
