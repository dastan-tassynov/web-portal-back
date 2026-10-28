package com.centernit.webportal.dto.payment;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

/**
 * Данные для оплаты картой: фронтенд подключает {@code scriptUrl} (payment-api.js банка)
 * и вызывает {@code halyk.pay(payment)} — банк открывает свою платёжную страницу.
 */
@Getter
@AllArgsConstructor
public class HalykPaymentDTO {
    private final String scriptUrl;
    private final Map<String, Object> payment;
    /** true — заказ уже оплачен (повторная оплата не нужна). */
    private final boolean alreadyPaid;
}
