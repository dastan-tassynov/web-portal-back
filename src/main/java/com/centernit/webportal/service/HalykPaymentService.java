package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.payment.HalykPaymentDTO;
import com.centernit.webportal.dto.payment.OrderDTO;
import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.OrderStatus;
import com.centernit.webportal.model.PaymentProvider;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.CourseOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Оплата картой через Halyk ePay.
 * <p>
 * Статус платежа подтверждается только запросом в банк (check-status), а не данными от браузера
 * или postLink: postLink лишь ускоряет проверку. Пока пользователь на странице оплаты, заказ
 * опрашивается каждые 30 секунд в течение часа — так же, как это делал Telegram-бот.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HalykPaymentService {

    static final Duration POLL_WINDOW = Duration.ofHours(1);

    private final CourseOrderRepository orderRepository;
    private final PaymentService paymentService;
    private final HalykClient halykClient;
    private final InvoiceNumberGenerator invoiceNumbers;
    private final AppProperties properties;
    private final Clock clock;

    /** Готовит оплату: токен на счёт и параметры для halyk.pay(...). */
    @Transactional
    public HalykPaymentDTO start(User user, Long orderId, Language language) {
        AppProperties.Halyk cfg = properties.getPayment().getHalyk();
        if (!cfg.isConfigured()) {
            throw new BadRequestException("Оплата картой временно недоступна");
        }
        CourseOrder order = paymentService.getOwnOrder(user, orderId);
        if (order.getStatus() == OrderStatus.PAID) {
            return new HalykPaymentDTO(cfg.scriptUrl(), Map.of(), true);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Заказ закрыт — оформите покупку заново");
        }

        // Повторная попытка: сначала проверяем прежний счёт — вдруг он уже оплачен.
        // Банк не принимает повторно счёт, по которому была попытка, поэтому выдаём новый номер.
        if (order.getPaymentStartedAt() != null) {
            if (refresh(order) == OrderStatus.PAID) {
                return new HalykPaymentDTO(cfg.scriptUrl(), Map.of(), true);
            }
            if (order.getStatus() != OrderStatus.PENDING) {
                throw new BadRequestException("Банк отклонил прошлую оплату — оформите покупку заново");
            }
            order.setExternalTransactionId(invoiceNumbers.next());
        }
        order.setPaymentSystem(PaymentProvider.HALYK);
        order.setPaymentStartedAt(LocalDateTime.now(clock));

        String invoiceId = order.getExternalTransactionId();
        String postLink = postLink();
        Map<String, Object> token;
        try {
            token = halykClient.paymentToken(invoiceId, order.getAmount(), postLink, postLink);
        } catch (RestClientException e) {
            log.error("Halyk token request failed: order={}, error={}", order.getId(), e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Не удалось связаться с Halyk Bank. Попробуйте ещё раз через минуту.");
        }

        String site = trimSlash(properties.getSiteUrl());
        Map<String, Object> payment = new LinkedHashMap<>();
        payment.put("invoiceId", invoiceId);
        payment.put("backLink", site + "/payment/result?order=" + order.getId());
        payment.put("failureBackLink", site + "/payment/result?order=" + order.getId() + "&failed=1");
        payment.put("postLink", postLink == null ? "" : postLink);
        payment.put("failurePostLink", postLink == null ? "" : postLink);
        payment.put("language", language == Language.KZ ? "kaz" : "rus");
        payment.put("description", paymentService.title(order, language));
        payment.put("accountId", String.valueOf(user.getId()));
        payment.put("terminal", cfg.getTerminalId());
        payment.put("amount", HalykClient.formatAmount(order.getAmount()));
        payment.put("currency", "KZT");
        payment.put("phone", user.getPhoneNumber() == null ? "" : user.getPhoneNumber());
        payment.put("email", user.getUsername());
        payment.put("cardSave", false);
        payment.put("auth", token);

        log.info("Halyk payment started: order={}, invoice={}", order.getId(), invoiceId);
        return new HalykPaymentDTO(cfg.scriptUrl(), payment, false);
    }

    /** Кнопка «Проверить оплату» и страница возврата из банка. */
    @Transactional
    public OrderDTO check(User user, Long orderId, Language language) {
        CourseOrder order = paymentService.getOwnOrder(user, orderId);
        if (order.getStatus() == OrderStatus.PENDING && order.getPaymentSystem() == PaymentProvider.HALYK
                && order.getPaymentStartedAt() != null && properties.getPayment().getHalyk().isConfigured()) {
            refresh(order);
        }
        return paymentService.toDto(order, language);
    }

    /** postLink от банка: тело не доверяем, только запускаем проверку по номеру счёта. */
    @Transactional
    public void onBankNotification(String invoiceId) {
        if (!StringUtils.hasText(invoiceId) || !properties.getPayment().getHalyk().isConfigured()) {
            return;
        }
        orderRepository.findByExternalTransactionId(invoiceId.trim())
                .filter(order -> order.getStatus() == OrderStatus.PENDING)
                .ifPresent(this::refresh);
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    @Transactional
    public void pollPending() {
        if (!properties.getPayment().getHalyk().isConfigured()) {
            return;
        }
        LocalDateTime since = LocalDateTime.now(clock).minus(POLL_WINDOW);
        List<CourseOrder> orders = orderRepository.findByStatusAndPaymentSystemAndPaymentStartedAtAfter(
                OrderStatus.PENDING, PaymentProvider.HALYK, since);
        for (CourseOrder order : orders) {
            refresh(order);
        }
    }

    /** Спрашивает банк и переводит заказ в PAID/FAILED. Ошибки сети не меняют заказ. */
    OrderStatus refresh(CourseOrder order) {
        try {
            HalykClient.PaymentStatus status = halykClient.checkStatus(order.getExternalTransactionId());
            switch (status.getResult()) {
                case PAID:
                    paymentService.markPaid(order, "HALYK-" + (status.getTransactionId() != null
                            ? status.getTransactionId() : order.getExternalTransactionId()));
                    break;
                case FAILED:
                    paymentService.markFailed(order);
                    break;
                default:
                    break;
            }
        } catch (RestClientException | IllegalStateException e) {
            log.warn("Halyk status check failed: order={}, error={}", order.getId(), e.getMessage());
        }
        return order.getStatus();
    }

    private String postLink() {
        String base = properties.getPayment().getHalyk().getPostLinkBaseUrl();
        return StringUtils.hasText(base) ? trimSlash(base) + "/api/payment/halyk/notify" : null;
    }

    private static String trimSlash(String url) {
        return url == null ? "" : url.replaceAll("/+$", "");
    }
}
