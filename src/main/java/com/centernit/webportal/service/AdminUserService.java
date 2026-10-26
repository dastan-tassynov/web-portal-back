package com.centernit.webportal.service;

import com.centernit.webportal.model.Role;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminUserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Изменение роли пользователя из административной панели
    @Transactional
    public User updateUserRole(Long userId, Role newRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        user.getRoles().clear();
        user.getRoles().add(newRole);
        return userRepository.save(user);
    }

    // Принудительный сброс пароля пользователя Администратором
    @Transactional
    public void resetUserPassword(Long userId, String newRawPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        user.setPassword(passwordEncoder.encode(newRawPassword));
//        user. some technical logic/save details...
        userRepository.save(user);
    }
}
