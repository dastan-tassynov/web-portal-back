package com.centernit.webportal.controller;

import com.centernit.webportal.dto.auth.AuthResponse;
import com.centernit.webportal.dto.auth.LoginRequest;
import com.centernit.webportal.dto.auth.RegisterRequest;
import com.centernit.webportal.dto.common.MessageResponse;
import com.centernit.webportal.dto.common.UserDTO;
import com.centernit.webportal.security.CurrentUserService;
import com.centernit.webportal.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUser;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return MessageResponse.of("Регистрация выполнена успешно");
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Текущий пользователь — фронтенд проверяет по нему роль и валидность токена. */
    @GetMapping("/me")
    public UserDTO me() {
        return UserDTO.from(currentUser.getCurrentUser());
    }
}
