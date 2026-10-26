package com.centernit.webportal.service;

import com.centernit.webportal.dto.content.ApplicationDTO;
import com.centernit.webportal.dto.content.CreateApplicationRequest;
import com.centernit.webportal.dto.content.SiteSettingsDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Application;
import com.centernit.webportal.model.ApplicationStatus;
import com.centernit.webportal.model.ApplicationType;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.SiteSetting;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.ApplicationRepository;
import com.centernit.webportal.repository.SiteSettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** Заявки в рабочие группы и в лекторы, а также переключатели приёма заявок. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationService {

    private static final String KEY_WORKGROUPS_OPEN = "applications.workgroups.open";
    private static final String KEY_LECTURER_OPEN = "applications.lecturer.open";

    private final ApplicationRepository applicationRepository;
    private final SiteSettingRepository settingRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    // ------------------------------------------------------------ настройки

    @Transactional(readOnly = true)
    public SiteSettingsDTO settings() {
        return new SiteSettingsDTO(flag(KEY_WORKGROUPS_OPEN, true), flag(KEY_LECTURER_OPEN, true));
    }

    @Transactional
    public SiteSettingsDTO updateSettings(SiteSettingsDTO request) {
        setFlag(KEY_WORKGROUPS_OPEN, request.isWorkgroupsOpen());
        setFlag(KEY_LECTURER_OPEN, request.isLecturerOpen());
        return settings();
    }

    // ------------------------------------------------------------ пользователь

    @Transactional(readOnly = true)
    public List<ApplicationDTO> mine(User user) {
        return applicationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(ApplicationDTO::forOwner).collect(Collectors.toList());
    }

    @Transactional
    public ApplicationDTO submit(User user, CreateApplicationRequest request) {
        SiteSettingsDTO settings = settings();
        boolean open = request.getType() == ApplicationType.WORKGROUP ? settings.isWorkgroupsOpen() : settings.isLecturerOpen();
        if (!open) {
            throw new BadRequestException("Приём заявок временно приостановлен");
        }
        if (applicationRepository.existsByUserIdAndTypeAndStatus(user.getId(), request.getType(), ApplicationStatus.NEW)) {
            throw new ConflictException("У вас уже есть заявка на рассмотрении");
        }
        Application application = new Application();
        application.setUser(user);
        application.setType(request.getType());
        application.setTopic(request.getTopic().trim());
        application.setMessage(StringUtils.hasText(request.getMessage()) ? request.getMessage().trim() : null);
        application.setStatus(ApplicationStatus.NEW);
        application.setCreatedAt(LocalDateTime.now(clock));
        log.info("Application submitted: type={}, user={}", request.getType(), user.getId());
        return ApplicationDTO.forOwner(applicationRepository.save(application));
    }

    // ------------------------------------------------------------ админка

    @Transactional(readOnly = true)
    public List<ApplicationDTO> byType(ApplicationType type) {
        return applicationRepository.findByTypeOrderByCreatedAtDesc(type).stream()
                .map(ApplicationDTO::forAdmin).collect(Collectors.toList());
    }

    @Transactional
    public ApplicationDTO decide(Long id, ApplicationStatus status, String comment) {
        if (status == ApplicationStatus.NEW) {
            throw new BadRequestException("Выберите «Одобрить» или «Отклонить»");
        }
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Заявка не найдена"));
        application.setStatus(status);
        application.setAdminComment(StringUtils.hasText(comment) ? comment.trim() : null);
        application.setDecidedAt(LocalDateTime.now(clock));

        String link = application.getType() == ApplicationType.WORKGROUP ? "/profile/workgroups" : "/profile/lecturer";
        notificationService.notify(application.getUser(),
                status == ApplicationStatus.APPROVED ? NotificationType.APPLICATION_APPROVED : NotificationType.APPLICATION_REJECTED,
                application.getTopic(), link);
        return ApplicationDTO.forAdmin(application);
    }

    private boolean flag(String key, boolean defaultValue) {
        return settingRepository.findById(key).map(s -> Boolean.parseBoolean(s.getValue())).orElse(defaultValue);
    }

    private void setFlag(String key, boolean value) {
        SiteSetting setting = settingRepository.findById(key).orElseGet(() -> {
            SiteSetting s = new SiteSetting();
            s.setKey(key);
            return s;
        });
        setting.setValue(String.valueOf(value));
        settingRepository.save(setting);
    }
}
