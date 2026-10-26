package com.centernit.webportal.service;

import com.centernit.webportal.dto.payment.KaspiCallbackResponse;
import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.OrderStatus;
import com.centernit.webportal.repository.CourseOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;

/**
 * Обработка запросов платёжного терминала Kaspi по протоколу «check / pay».
 * <p>
 * ЗАГЛУШКА: коды результатов и формат ответа взяты из типового протокола платёжных
 * терминалов. Когда будет получена спецификация Kaspi — сверить коды {@link Result} и
 * формат ответа (возможно, потребуется XML), остальная логика останется прежней.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KaspiCallbackService {

    /** Коды ответа терминалу. */
    static final class Result {
        static final int OK = 0;
        static final int ACCOUNT_NOT_FOUND = 1;
        static final int WRONG_AMOUNT = 2;
        static final int ALREADY_PAID = 3;
        static final int INTERNAL_ERROR = 5;

        private Result() {
        }
    }

    private final CourseOrderRepository orderRepository;
    private final PaymentService paymentService;

    @Transactional
    public KaspiCallbackResponse handle(String command, String txnId, String account, BigDecimal sum) {
        String cmd = command == null ? "" : command.trim().toLowerCase(Locale.ROOT);
        switch (cmd) {
            case "check":
                return check(txnId, account, sum);
            case "pay":
                return pay(txnId, account, sum);
            default:
                return new KaspiCallbackResponse(txnId, null, null, Result.INTERNAL_ERROR, "Unknown command");
        }
    }

    /** Можно ли принять платёж по этому счёту. */
    private KaspiCallbackResponse check(String txnId, String account, BigDecimal sum) {
        Optional<CourseOrder> found = orderRepository.findByExternalTransactionId(account);
        if (found.isEmpty()) {
            return new KaspiCallbackResponse(txnId, null, null, Result.ACCOUNT_NOT_FOUND, "Счёт не найден");
        }
        CourseOrder order = found.get();
        if (order.getStatus() == OrderStatus.PAID) {
            return new KaspiCallbackResponse(txnId, null, order.getAmount(), Result.ALREADY_PAID, "Счёт уже оплачен");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            return new KaspiCallbackResponse(txnId, null, null, Result.ACCOUNT_NOT_FOUND, "Счёт закрыт");
        }
        if (sum != null && !PaymentService.amountMatches(order, sum)) {
            return new KaspiCallbackResponse(txnId, null, order.getAmount(), Result.WRONG_AMOUNT, "Неверная сумма");
        }
        return new KaspiCallbackResponse(txnId, null, order.getAmount(), Result.OK, "OK");
    }

    /** Фиксация платежа. Повтор с тем же txn_id возвращает тот же успешный ответ. */
    private KaspiCallbackResponse pay(String txnId, String account, BigDecimal sum) {
        if (txnId == null || txnId.isBlank()) {
            return new KaspiCallbackResponse(txnId, null, null, Result.INTERNAL_ERROR, "txn_id is required");
        }
        Optional<CourseOrder> byTxn = orderRepository.findByProviderTransactionId(txnId);
        if (byTxn.isPresent()) {
            return new KaspiCallbackResponse(txnId, String.valueOf(byTxn.get().getId()), byTxn.get().getAmount(),
                    Result.OK, "Платёж уже проведён");
        }

        Optional<CourseOrder> found = orderRepository.findByExternalTransactionId(account);
        if (found.isEmpty()) {
            return new KaspiCallbackResponse(txnId, null, null, Result.ACCOUNT_NOT_FOUND, "Счёт не найден");
        }
        CourseOrder order = found.get();
        if (order.getStatus() == OrderStatus.PAID) {
            return new KaspiCallbackResponse(txnId, null, order.getAmount(), Result.ALREADY_PAID, "Счёт уже оплачен другим платежом");
        }
        if (!PaymentService.amountMatches(order, sum)) {
            log.warn("Kaspi pay with wrong amount: order={}, expected={}, got={}", order.getId(), order.getAmount(), sum);
            return new KaspiCallbackResponse(txnId, null, order.getAmount(), Result.WRONG_AMOUNT, "Неверная сумма");
        }
        paymentService.markPaid(order, txnId);
        return new KaspiCallbackResponse(txnId, String.valueOf(order.getId()), order.getAmount(), Result.OK, "OK");
    }
}
