package com.centernit.webportal.service;

import com.centernit.webportal.dto.common.UserDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ForbiddenException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Role;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Управление пользователями. Доступно только SUPERADMIN (проверяется в контроллере).
 * Защита от эскалации: суперадмин не может понизить сам себя, а роль SUPERADMIN
 * через API не выдаётся вообще — только напрямую в БД.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll(Sort.by("id")).stream().map(UserDTO::from).collect(Collectors.toList());
    }

    @Transactional
    public UserDTO changeRole(User actor, Long userId, Role newRole) {
        if (newRole == Role.ROLE_SUPERADMIN) {
            throw new ForbiddenException("Роль SUPERADMIN нельзя назначить через интерфейс");
        }
        User user = getUser(userId);
        if (user.getId().equals(actor.getId())) {
            throw new BadRequestException("Нельзя изменить собственную роль");
        }
        if (user.hasRole(Role.ROLE_SUPERADMIN)) {
            throw new ForbiddenException("Нельзя изменить роль суперадминистратора");
        }
        user.getRoles().clear();
        user.getRoles().add(newRole);
        log.info("Role changed: user={} -> {} by superadmin={}", userId, newRole, actor.getId());
        return UserDTO.from(user);
    }

    @Transactional
    public void resetPassword(User actor, Long userId, String newPassword) {
        User user = getUser(userId);
        if (user.hasRole(Role.ROLE_SUPERADMIN) && !user.getId().equals(actor.getId())) {
            throw new ForbiddenException("Нельзя сбросить пароль другому суперадминистратору");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        log.info("Password reset: user={} by superadmin={}", userId, actor.getId());
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }
}
