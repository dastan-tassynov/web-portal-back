package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;

/**
 * Письма пользователям. Пока app.mail.enabled=false, письмо не отправляется,
 * а его суть пишется в лог — так можно разрабатывать без SMTP.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties properties;

    /** @return true, если письмо ушло (или выключенный режим записал его в лог). */
    public boolean sendVerificationCode(String email, String code) {
        String subject = "Код подтверждения: " + code + " — ЦОНИТ";
        String html = "<div style=\"font-family:Arial,sans-serif;font-size:15px;color:#1f1d2b\">"
                + "<p>Здравствуйте!</p>"
                + "<p>Ваш код подтверждения для регистрации на сайте ЦОНИТ:</p>"
                + "<p style=\"font-size:32px;font-weight:bold;letter-spacing:8px;color:#3d37f0\">" + code + "</p>"
                + "<p>Код действует 15 минут. Если вы не регистрировались — просто проигнорируйте это письмо.</p>"
                + "<hr style=\"border:none;border-top:1px solid #eee\">"
                + "<p>Сәлеметсіз бе! ЦОНИТ сайтында тіркелуге арналған растау коды: <b>" + code + "</b>. "
                + "Код 15 минут жарамды.</p>"
                + "</div>";
        return send(email, subject, html, "verification code for " + email + ": " + code);
    }

    private boolean send(String to, String subject, String html, String logLine) {
        AppProperties.Mail cfg = properties.getMail();
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!cfg.isEnabled() || sender == null) {
            log.warn("Mail disabled (app.mail.enabled=false) — {}", logLine);
            return true;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(cfg.getFrom(), "ЦОНИТ");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            sender.send(message);
            log.info("Mail sent to {}: {}", to, subject.replaceAll("\\d{4}", "****"));
            return true;
        } catch (MailException | MessagingException | java.io.UnsupportedEncodingException e) {
            log.error("Mail to {} failed: {}", to, e.getMessage());
            return false;
        }
    }
}
