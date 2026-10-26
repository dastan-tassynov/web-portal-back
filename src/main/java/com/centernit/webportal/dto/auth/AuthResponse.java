package com.centernit.webportal.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** Ответ на логин. Формат совместим с прежним (token, username, fullName, roles). */
@Getter
@AllArgsConstructor
public class AuthResponse {
    private final String token;
    private final String username;
    private final String fullName;
    private final List<String> roles;
}
