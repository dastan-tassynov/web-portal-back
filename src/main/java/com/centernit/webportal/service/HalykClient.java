package com.centernit.webportal.service;

import com.centernit.webportal.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;

/**
 * HTTP-клиент Halyk ePay (homebank.kz) — та же схема, что работает в Telegram-боте:
 * <ol>
 *     <li>токен на конкретный платёж (scope=payment, invoiceID, amount) — отдаётся в payment-api.js;</li>
 *     <li>сервисный токен (scope=webapi …) — для проверки статуса транзакции по invoiceId.</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HalykClient {

    private static final String STATUS_SCOPE = "webapi usermanagement email_send verification statement statistics payment";

    private final RestTemplate restTemplate;
    private final AppProperties properties;
    private final Clock clock;

    private volatile String serviceToken;
    private volatile Instant serviceTokenExpiresAt = Instant.EPOCH;

    /** Токен на оплату одного счёта. Возвращается целиком (access_token, expires_in, …) — его ждёт payment-api.js. */
    public Map<String, Object> paymentToken(String invoiceId, BigDecimal amount, String postLink, String failurePostLink) {
        AppProperties.Halyk cfg = config();
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "client_credentials");
        body.add("scope", "payment");
        body.add("client_id", cfg.getClientId());
        body.add("client_secret", cfg.getClientSecret());
        body.add("invoiceID", invoiceId);
        body.add("amount", formatAmount(amount));
        body.add("currency", "KZT");
        body.add("terminal", cfg.getTerminalId());
        body.add("postLink", postLink == null ? "" : postLink);
        body.add("failurePostLink", failurePostLink == null ? "" : failurePostLink);
        return requestToken(cfg, body);
    }

    /** Статус оплаты по нашему номеру счёта. */
    public PaymentStatus checkStatus(String invoiceId) {
        AppProperties.Halyk cfg = config();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(serviceToken(cfg));
        try {
            JsonNode json = restTemplate.exchange(cfg.statusUrl() + invoiceId, HttpMethod.GET,
                    new HttpEntity<>(headers), JsonNode.class).getBody();
            return PaymentStatus.from(json);
        } catch (HttpClientErrorException.Unauthorized e) {
            serviceTokenExpiresAt = Instant.EPOCH; // токен отозван — получим новый в следующий раз
            throw e;
        }
    }

    private synchronized String serviceToken(AppProperties.Halyk cfg) {
        if (serviceToken != null && clock.instant().isBefore(serviceTokenExpiresAt)) {
            return serviceToken;
        }
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "client_credentials");
        body.add("scope", STATUS_SCOPE);
        body.add("client_id", cfg.getClientId());
        body.add("client_secret", cfg.getClientSecret());
        body.add("terminal", cfg.getTerminalId());
        Map<String, Object> token = requestToken(cfg, body);
        serviceToken = String.valueOf(token.get("access_token"));
        long expiresIn = token.get("expires_in") instanceof Number ? ((Number) token.get("expires_in")).longValue() : 600;
        serviceTokenExpiresAt = clock.instant().plusSeconds(Math.max(60, expiresIn - 60));
        return serviceToken;
    }

    private Map<String, Object> requestToken(AppProperties.Halyk cfg, MultiValueMap<String, String> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        Map<String, Object> token = restTemplate.exchange(cfg.tokenUrl(), HttpMethod.POST, new HttpEntity<>(body, headers),
                new ParameterizedTypeReference<Map<String, Object>>() { }).getBody();
        if (token == null || token.get("access_token") == null) {
            throw new RestClientException("Halyk не выдал токен");
        }
        return token;
    }

    private AppProperties.Halyk config() {
        AppProperties.Halyk cfg = properties.getPayment().getHalyk();
        if (!cfg.isConfigured()) {
            throw new IllegalStateException("Оплата Halyk не настроена (app.payment.halyk.*)");
        }
        return cfg;
    }

    static String formatAmount(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }

    /** Итог проверки статуса. */
    @Getter
    public static class PaymentStatus {
        public enum Result { PAID, FAILED, PENDING, NOT_FOUND }

        private final Result result;
        private final String transactionId;
        private final String raw;

        PaymentStatus(Result result, String transactionId, String raw) {
            this.result = result;
            this.transactionId = transactionId;
            this.raw = raw;
        }

        /**
         * resultCode 100 — транзакция найдена; 101 — отклонена; 102/107 — не найдена (ещё не платили).
         * statusName: CHARGE/AUTH — деньги списаны/заблокированы; REJECT/FAILED/CANCEL — отказ; 3D/NEW — в процессе.
         */
        static PaymentStatus from(JsonNode json) {
            if (json == null) {
                return new PaymentStatus(Result.PENDING, null, null);
            }
            String raw = json.toString();
            String code = json.path("resultCode").asText("");
            JsonNode tx = json.path("transaction");
            String status = tx.path("statusName").asText("").toUpperCase();
            String txId = tx.hasNonNull("id") ? tx.get("id").asText() : null;

            if ("CHARGE".equals(status) || "AUTH".equals(status)) {
                return new PaymentStatus(Result.PAID, txId, raw);
            }
            if ("REJECT".equals(status) || "FAILED".equals(status) || "CANCEL".equals(status) || "101".equals(code)) {
                return new PaymentStatus(Result.FAILED, txId, raw);
            }
            if ("102".equals(code) || "107".equals(code)) {
                return new PaymentStatus(Result.NOT_FOUND, null, raw);
            }
            return new PaymentStatus(Result.PENDING, txId, raw);
        }
    }
}
