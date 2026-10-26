package com.centernit.webportal.dto.auth;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class LoginRequest {
    @NotBlank(message = "Введите e-mail")
    private String username;
    @NotBlank(message = "Введите пароль")
    private String password;
}
