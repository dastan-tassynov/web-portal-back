package com.centernit.webportal.security;

import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Единая точка получения текущего пользователя — вместо копипасты
 * «principal == null → 401, findByUsername → orElseThrow» в каждом контроллере.
 */
@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public User getCurrentUser() {
        return userRepository.findByUsername(getCurrentUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация"));
    }

    /** Пользователь, если запрос авторизован (для публичных страниц с персональными данными). */
    public java.util.Optional<User> findCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return java.util.Optional.empty();
        }
        return userRepository.findByUsername(authentication.getName());
    }

    public String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация");
        }
        return authentication.getName();
    }
}
