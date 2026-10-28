package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.model.EmailCode;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.EmailCodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Подтверждение e-mail 4-значным кодом.
 * Код хранится хэшем, живёт app.mail.code-ttl, после max-code-attempts неверных вводов сгорает,
 * повторная отправка — не чаще раза в resend-cooldown-seconds.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    public static final String CODE_INVALID = "CODE_INVALID";
    public static final String CODE_EXPIRED = "CODE_EXPIRED";

    private final EmailCodeRepository codeRepository;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** Создать новый код и отправить письмо. */
    @Transactional
    public void sendCode(User user, boolean respectCooldown) {
        AppProperties.Mail cfg = properties.getMail();
        LocalDateTime now = LocalDateTime.now(clock);
        EmailCode code = codeRepository.findByUserId(user.getId()).orElseGet(EmailCode::new);
        if (respectCooldown && code.getSentAt() != null) {
            long waited = Duration.between(code.getSentAt(), now).getSeconds();
            if (waited < cfg.getResendCooldownSeconds()) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RESEND_COOLDOWN",
                        "Новый код можно запросить через " + (cfg.getResendCooldownSeconds() - waited) + " сек.");
            }
        }
        String plain = generate();
        code.setUser(user);
        code.setCodeHash(passwordEncoder.encode(plain));
        code.setSentAt(now);
        code.setExpiresAt(now.plus(cfg.getCodeTtl()));
        code.setAttempts(0);
        codeRepository.save(code);
        if (!mailService.sendVerificationCode(user.getUsername(), plain)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "MAIL_FAILED",
                    "Не удалось отправить письмо. Проверьте e-mail или попробуйте позже.");
        }
    }

    /** Проверить код; при успехе e-mail подтверждён, код удаляется. */
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(User user, String rawCode) {
        String input = rawCode == null ? "" : rawCode.trim();
        if (!input.matches("\\d{4}")) {
            throw new BadRequestException("Введите 4 цифры из письма");
        }
        EmailCode code = codeRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, CODE_EXPIRED, "Код не найден — запросите новый"));
        if (LocalDateTime.now(clock).isAfter(code.getExpiresAt())
                || code.getAttempts() >= properties.getMail().getMaxCodeAttempts()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, CODE_EXPIRED, "Код больше не действует — запросите новый");
        }
        if (!passwordEncoder.matches(input, code.getCodeHash())) {
            code.setAttempts(code.getAttempts() + 1);
            int left = properties.getMail().getMaxCodeAttempts() - code.getAttempts();
            throw new ApiException(HttpStatus.BAD_REQUEST, left > 0 ? CODE_INVALID : CODE_EXPIRED,
                    left > 0 ? "Неверный код. Осталось попыток: " + left : "Код больше не действует — запросите новый");
        }
        user.setEmailVerified(true);
        codeRepository.delete(code);
        log.info("E-mail verified: user={}", user.getId());
    }

    String generate() {
        return String.format("%04d", random.nextInt(10_000));
    }
}
