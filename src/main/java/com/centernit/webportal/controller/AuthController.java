package com.centernit.webportal.controller;

import com.centernit.webportal.dto.auth.AuthResponse;
import com.centernit.webportal.dto.auth.LoginRequest;
import com.centernit.webportal.dto.auth.RegisterRequest;
import com.centernit.webportal.dto.auth.RegisterResponse;
import com.centernit.webportal.dto.auth.ResendCodeRequest;
import com.centernit.webportal.dto.auth.VerifyEmailRequest;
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
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request)
                .map(RegisterResponse::loggedIn)
                .orElseGet(() -> RegisterResponse.codeSent(
                        "Мы отправили код подтверждения на " + request.getUsername().trim()));
    }

    /** Код из письма → e-mail подтверждён и сразу выдаётся токен (вход). */
    @PostMapping("/verify-email")
    public AuthResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        return authService.verifyEmail(request.getEmail(), request.getCode());
    }

    @PostMapping("/resend-code")
    public MessageResponse resendCode(@Valid @RequestBody ResendCodeRequest request) {
        authService.resendCode(request.getEmail());
        return MessageResponse.of("Если такой e-mail ожидает подтверждения, мы отправили новый код");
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
