package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Только чтение базы Telegram-бота (таблицы certificates, users, courses) — чтобы страница проверки
 * на сайте подтверждала и сертификаты, выданные ботом. На выдачу номеров сайтом не влияет.
 * Пул создаётся здесь, а не бином DataSource, чтобы не мешать основной базе сайта (JPA).
 */
@Slf4j
@Component
public class BotCertificateRegistry {

    private final AppProperties.BotDb settings;
    private volatile JdbcTemplate jdbc;
    private HikariDataSource dataSource;

    public BotCertificateRegistry(AppProperties properties) {
        this.settings = properties.getBotDb();
    }

    public boolean isEnabled() {
        return settings.isEnabled();
    }

    /** Сертификат бота по номеру; база бота недоступна — «не найдено» (проверка сайта не падает). */
    public Optional<BotCertificate> find(String number) {
        if (!isEnabled()) {
            return Optional.empty();
        }
        try {
            List<BotCertificate> found = jdbc().query(
                    "select c.certificate_number, c.issue_date, u.full_name, co.programm_name "
                            + "from certificates c left join users u on u.id = c.user_id left join courses co on co.programm_id = c.course_id "
                            + "where c.certificate_number = ?",
                    (rs, i) -> new BotCertificate(rs.getString(1), rs.getObject(2, LocalDate.class),
                            rs.getString(3), rs.getString(4)),
                    number);
            return found.stream().findFirst();
        } catch (RuntimeException e) {
            log.warn("Bot DB lookup failed for certificate {}: {}", number, e.getMessage());
            return Optional.empty();
        }
    }

    private JdbcTemplate jdbc() {
        JdbcTemplate current = jdbc;
        if (current == null) {
            synchronized (this) {
                if (jdbc == null) {
                    HikariConfig config = new HikariConfig();
                    config.setJdbcUrl(settings.getUrl());
                    config.setUsername(settings.getUsername());
                    config.setPassword(settings.getPassword());
                    config.setPoolName("bot-db");
                    config.setMaximumPoolSize(2);
                    config.setMinimumIdle(0);
                    config.setReadOnly(true);
                    config.setConnectionTimeout(5_000);
                    dataSource = new HikariDataSource(config);
                    jdbc = new JdbcTemplate(dataSource);
                }
                current = jdbc;
            }
        }
        return current;
    }

    @PreDestroy
    void close() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Value
    public static class BotCertificate {
        String number;
        LocalDate issuedAt;
        String fullName;
        String courseTitle;
    }
}
