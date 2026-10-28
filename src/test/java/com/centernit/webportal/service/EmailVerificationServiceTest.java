package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.model.EmailCode;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.EmailCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class EmailVerificationServiceTest {

    private final EmailCodeRepository repository = mock(EmailCodeRepository.class);
    private final MailService mail = mock(MailService.class);
    private final AppProperties properties = new AppProperties();
    private Clock clock = Clock.fixed(Instant.parse("2026-10-29T10:00:00Z"), ZoneOffset.UTC);
    private EmailVerificationService service;
    private User user;
    private EmailCode stored;

    @BeforeEach
    void setUp() {
        service = new EmailVerificationService(repository, mail, new BCryptPasswordEncoder(4), properties, clock);
        user = new User();
        user.setId(7L);
        user.setUsername("a@b.kz");
        user.setEmailVerified(false);
        when(mail.sendVerificationCode(anyString(), anyString())).thenReturn(true);
        when(repository.save(any(EmailCode.class))).thenAnswer(inv -> { stored = inv.getArgument(0); return stored; });
        when(repository.findByUserId(7L)).thenAnswer(inv -> Optional.ofNullable(stored));
    }

    private String sendAndCaptureCode() {
        service.sendCode(user, false);
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(mail, atLeastOnce()).sendVerificationCode(eq("a@b.kz"), code.capture());
        return code.getValue();
    }

    @Test
    void correctCodeConfirmsEmail() {
        String code = sendAndCaptureCode();
        assertThat(code).matches("\\d{4}");
        service.verify(user, code);
        assertThat(user.isEmailConfirmed()).isTrue();
    }

    @Test
    void wrongCodeBurnsAfterFiveAttempts() {
        String code = sendAndCaptureCode();
        String wrong = code.equals("0000") ? "1111" : "0000";
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.verify(user, wrong)).isInstanceOf(ApiException.class);
        }
        assertThatThrownBy(() -> service.verify(user, code))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo(EmailVerificationService.CODE_EXPIRED);
        assertThat(user.isEmailConfirmed()).isFalse();
    }

    @Test
    void resendIsRateLimited() {
        sendAndCaptureCode();
        assertThatThrownBy(() -> service.sendCode(user, true))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo("RESEND_COOLDOWN");
    }

    @Test
    void legacyUsersWithoutFlagAreConfirmed() {
        User legacy = new User();
        assertThat(legacy.isEmailConfirmed()).isTrue();
    }
}
