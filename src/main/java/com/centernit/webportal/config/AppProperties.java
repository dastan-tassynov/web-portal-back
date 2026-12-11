package com.centernit.webportal.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Типизированные настройки приложения (префикс {@code app.*} в application.properties).
 * Приложение не стартует, если обязательные значения не заданы.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    @Valid
    private final Jwt jwt = new Jwt();
    @Valid
    private final Cors cors = new Cors();
    @Valid
    private final Storage storage = new Storage();
    @Valid
    private final Orleu orleu = new Orleu();
    @Valid
    private final Quiz quiz = new Quiz();
    @Valid
    private final Payment payment = new Payment();
    @Valid
    private final Mail mail = new Mail();
    /** База Telegram-бота: только чтение, чтобы проверка на сайте находила сертификаты бота. */
    private final BotDb botDb = new BotDb();
    /** Адрес фронтенда — для ссылок возврата после оплаты. */
    private String siteUrl = "http://localhost:4200";

    @Getter
    @Setter
    public static class Jwt {
        /** Base64-секрет, минимум 32 байта после декодирования. */
        @NotBlank(message = "Не задан app.jwt.secret")
        private String secret;
        @NotNull
        private Duration expiration = Duration.ofHours(24);
        /** Время жизни ссылки на видео (подписанный токен в URL). */
        @NotNull
        private Duration streamTokenTtl = Duration.ofHours(4);
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class BotDb {
        /** jdbc:postgresql://localhost:5432/center. Пусто — проверка ищет только сертификаты сайта. */
        private String url;
        private String username;
        private String password;

        public boolean isEnabled() {
            return url != null && !url.isBlank();
        }
    }

    @Getter
    @Setter
    public static class Storage {
        @NotBlank
        private String videoDir;
        @NotBlank
        private String adsDir;
        @NotBlank
        private String documentsDir;
        /** Файлы пользователей (документы об образовании). Не отдаются публично. */
        @NotBlank
        private String userFilesDir = "./storage/user-files";
        /** PDF-планы курсов. */
        @NotBlank
        private String coursePlansDir = "./storage/course-plans";
    }

    @Getter
    @Setter
    public static class Orleu {
        /** Выключатель отправки в реестр (LMS) Өрлеу. */
        private boolean enabled = true;
        /** Боевой: https://api.orleu-edu.kz, тестовый: https://api-dev.orleu.edu.kz */
        private String baseUrl;
        private String bin;
        /** JWT-токен организации (без слова Bearer). Пустой — отправка выключена. */
        private String token;
        private String verifyUrl;
        /** Тип курса ПК из справочника /coursetypes: 1 — краткосрочные, 2 — долгосрочные, 3 — переподготовка. */
        @Min(1)
        @Max(3)
        private int courseQualTypeId = 2;
        /**
         * Часы, которые уходят в реестр. Как в Telegram-боте — 80 (столько напечатано на бланке сертификата).
         * Пусто — берутся часы из карточки курса.
         */
        private Integer reportedHours = 80;
        private String formOfStudy = "Дистанционная";
        private String formOfStudyKz = "Қашықтықтан";
        /** Сколько раз автоматически повторять отправку при сбоях связи. */
        @Min(1)
        private int maxRetries = 10;
        /** Как в боте: каждая новая программа из /op сразу становится курсом в каталоге (наполняет админ). */
        private boolean autoCreateCourses = true;
        /** Цена и часы для курса, созданного из программы Өрлеу (как в боте: 18 000 тг, бланки — 80 часов). */
        private java.math.BigDecimal defaultCoursePrice = new java.math.BigDecimal("18000");
        private int defaultCourseHours = 80;

        public boolean isEnabled() {
            return enabled && token != null && !token.isBlank() && baseUrl != null && !baseUrl.isBlank();
        }

        public String url(String path) {
            return baseUrl.replaceAll("/+$", "") + path;
        }
    }

    @Getter
    @Setter
    public static class Quiz {
        @Min(1)
        private int questionsPerAttempt = 10;
        /** Сколько раз можно сдавать тест; дальше доступ открывает администратор (ещё столько же попыток). */
        @Min(1)
        private int maxAttempts = 3;
        @Min(1)
        @Max(100)
        private int passingScorePercent = 70;
    }

    @Getter
    @Setter
    public static class Payment {
        @Valid
        private final Kaspi kaspi = new Kaspi();
        @Valid
        private final Halyk halyk = new Halyk();
    }

    /** Отправка писем (код подтверждения e-mail). */
    @Getter
    @Setter
    public static class Mail {
        /** false — письма не уходят, код пишется в лог (разработка). */
        private boolean enabled;
        private String from;
        /**
         * Требовать 4-значный код из письма при регистрации.
         * false — код не нужен: после регистрации сразу вход (пока почта не настроена).
         */
        private boolean verificationRequired = true;
        /** Срок жизни кода подтверждения. */
        @NotNull
        private Duration codeTtl = Duration.ofMinutes(15);
        /** Не чаще одного письма в столько секунд. */
        @Min(10)
        private int resendCooldownSeconds = 60;
        /** Столько неверных вводов — и код сгорает. */
        @Min(1)
        private int maxCodeAttempts = 5;
    }

    /** Halyk ePay (homebank.kz). */
    @Getter
    @Setter
    public static class Halyk {
        private boolean enabled;
        private boolean testMode;
        private String clientId;
        private String clientSecret;
        private String terminalId;
        /** Публичный адрес бэкенда для postLink; пусто — только опрос статуса. */
        private String postLinkBaseUrl;

        public String tokenUrl() {
            return testMode ? "https://testoauth.homebank.kz/epay2/oauth2/token"
                    : "https://epay-oauth.homebank.kz/oauth2/token";
        }

        public String statusUrl() {
            return testMode ? "https://testepay.homebank.kz/api/check-status/payment/transaction/"
                    : "https://epay-api.homebank.kz/check-status/payment/transaction/";
        }

        public String scriptUrl() {
            return testMode ? "https://test-epay.homebank.kz/payform/payment-api.js"
                    : "https://epay.homebank.kz/payform/payment-api.js";
        }

        public boolean isConfigured() {
            return enabled && clientId != null && !clientId.isBlank()
                    && clientSecret != null && !clientSecret.isBlank()
                    && terminalId != null && !terminalId.isBlank();
        }
    }

    @Getter
    @Setter
    public static class Kaspi {
        private boolean stubEnabled;
        private boolean callbackEnabled;
        private List<String> allowedIps = new ArrayList<>();
        private String callbackUsername;
        private String callbackPassword;
    }
}
