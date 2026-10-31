package com.centernit.webportal.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Ответ на регистрацию.
 * verificationRequired=true — на почту ушёл код, auth пустой.
 * verificationRequired=false — код отключён, в auth токен для входа.
 */
@Getter
@AllArgsConstructor
public class RegisterResponse {
    private final String message;
    private final boolean verificationRequired;
    private final AuthResponse auth;

    public static RegisterResponse codeSent(String message) {
        return new RegisterResponse(message, true, null);
    }

    public static RegisterResponse loggedIn(AuthResponse auth) {
        return new RegisterResponse("Регистрация прошла успешно", false, auth);
    }
}
