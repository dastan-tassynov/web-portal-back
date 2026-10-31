package com.centernit.webportal.service;

import com.centernit.webportal.common.PhoneNumbers;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.auth.AuthResponse;
import com.centernit.webportal.dto.auth.LoginRequest;
import com.centernit.webportal.dto.auth.RegisterRequest;
import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.model.Role;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.UserRepository;
import com.centernit.webportal.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Неверный логин или пароль";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailVerificationService emailVerification;
    private final AppProperties properties;

    /**
     * Хэш-«пустышка»: если пользователя нет, всё равно выполняем проверку BCrypt.
     * Так время ответа одинаковое и по нему нельзя узнать, зарегистрирован ли e-mail.
     */
    private String dummyHash;

    /**
     * Регистрация. Если код из письма включён (app.mail.verification-required=true) —
     * отправляем код и возвращаем empty: войти можно после подтверждения.
     * Если выключен — e-mail сразу считается подтверждённым и сразу выполняется вход.
     */
    @Transactional
    public Optional<AuthResponse> register(RegisterRequest request) {
        String username = normalizeEmail(request.getUsername());
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Пользователь с таким e-mail уже зарегистрирован");
        }
        if (userRepository.existsByIin(request.getIin())) {
            throw new ConflictException("Пользователь с таким ИИН уже зарегистрирован");
        }

        User user = new User();
        user.setUsername(username);
        user.setIin(request.getIin());
        user.setFullName(request.getFullName().trim());
        user.setPhoneNumber(PhoneNumbers.normalize(request.getPhoneNumber()));
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.getRoles().add(Role.ROLE_USER);
        boolean codeRequired = verificationRequired();
        user.setEmailVerified(!codeRequired);
        userRepository.save(user);
        log.info("New user registered: id={}, email code required={}", user.getId(), codeRequired);
        if (!codeRequired) {
            return Optional.of(authResponse(user));
        }
        // Код на почту; войти можно только после подтверждения
        emailVerification.sendCode(user, false);
        return Optional.empty();
    }

    public boolean verificationRequired() {
        return properties.getMail().isVerificationRequired();
    }

    /** Ввод кода из письма. Успех — e-mail подтверждён и сразу выполняется вход. */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse verifyEmail(String email, String code) {
        User user = findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, EmailVerificationService.CODE_INVALID, "Неверный код"));
        if (!user.isEmailConfirmed()) {
            emailVerification.verify(user, code);
        }
        return authResponse(user);
    }

    /** Новый код. Ответ одинаковый, есть ли такой e-mail или нет — чтобы нельзя было перебирать адреса. */
    @Transactional
    public void resendCode(String email) {
        findByEmail(email)
                .filter(user -> !user.isEmailConfirmed())
                .ifPresent(user -> emailVerification.sendCode(user, true));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String username = normalizeEmail(request.getUsername());
        Optional<User> user = userRepository.findByUsername(username)
                .or(() -> userRepository.findByUsernameIgnoreCase(username));

        String hash = user.map(User::getPassword).orElseGet(this::dummyHash);
        boolean matches = passwordEncoder.matches(request.getPassword(), hash);
        if (user.isEmpty() || !matches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }

        User u = user.get();
        if (!u.isEmailConfirmed() && verificationRequired()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Подтвердите e-mail: введите код из письма");
        }
        return authResponse(u);
    }

    private Optional<User> findByEmail(String email) {
        String username = normalizeEmail(email);
        return userRepository.findByUsername(username).or(() -> userRepository.findByUsernameIgnoreCase(username));
    }

    private AuthResponse authResponse(User u) {
        return new AuthResponse(
                jwtService.generateAccessToken(u.getUsername()),
                u.getUsername(),
                u.getDisplayName(),
                u.getRoles().stream().map(Enum::name).sorted().collect(Collectors.toList()));
    }

    private String dummyHash() {
        if (dummyHash == null) {
            dummyHash = passwordEncoder.encode("dummy-password-for-timing");
        }
        return dummyHash;
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
