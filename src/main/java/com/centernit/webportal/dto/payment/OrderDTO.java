package com.centernit.webportal.dto.payment;

import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.OrderStatus;
import com.centernit.webportal.model.PaymentProvider;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class OrderDTO {
    private final Long id;
    /** COURSE или CONTEST. */
    private final String kind;
    private final Long subjectId;
    private final Long nominationId;
    /** Название курса или «Конкурс — номинация». */
    private final String subjectTitle;
    private final BigDecimal amount;
    private final String currency;
    private final OrderStatus status;
    private final PaymentProvider paymentSystem;
    /** Номер счёта (invoiceId в Halyk, лицевой счёт в Kaspi). */
    private final String invoiceNumber;
    private final LocalDateTime createdAt;
    private final LocalDateTime paidAt;
    /** Доступна ли тестовая кнопка «Оплатить» (режим заглушки). */
    private final boolean stubPaymentAvailable;
    /** Доступна ли оплата картой через Halyk ePay. */
    private final boolean halykAvailable;

    public static OrderDTO from(CourseOrder order, String title, boolean stubEnabled, boolean halykEnabled) {
        boolean pending = order.getStatus() == OrderStatus.PENDING;
        return OrderDTO.builder()
                .id(order.getId())
                .kind(order.getNomination() != null ? "CONTEST" : "COURSE")
                .subjectId(order.getSubject() != null ? order.getSubject().getId() : null)
                .nominationId(order.getNomination() != null ? order.getNomination().getId() : null)
                .subjectTitle(title)
                .amount(order.getAmount())
                .currency("KZT")
                .status(order.getStatus())
                .paymentSystem(order.getPaymentSystem())
                .invoiceNumber(order.getExternalTransactionId())
                .createdAt(order.getCreatedAt())
                .paidAt(order.getPaidAt())
                .stubPaymentAvailable(stubEnabled && pending)
                .halykAvailable(halykEnabled && pending)
                .build();
    }
}
