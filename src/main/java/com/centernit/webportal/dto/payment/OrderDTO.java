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
    private final Long subjectId;
    private final String subjectTitle;
    private final BigDecimal amount;
    private final String currency;
    private final OrderStatus status;
    private final PaymentProvider paymentSystem;
    /** Номер счёта, по которому платят в Kaspi. */
    private final String invoiceNumber;
    private final LocalDateTime createdAt;
    private final LocalDateTime paidAt;
    /** Доступна ли тестовая кнопка «Оплатить» (режим заглушки). */
    private final boolean stubPaymentAvailable;

    public static OrderDTO from(CourseOrder order, String subjectTitle, boolean stubPaymentAvailable) {
        return OrderDTO.builder()
                .id(order.getId())
                .subjectId(order.getSubject().getId())
                .subjectTitle(subjectTitle)
                .amount(order.getAmount())
                .currency("KZT")
                .status(order.getStatus())
                .paymentSystem(order.getPaymentSystem())
                .invoiceNumber(order.getExternalTransactionId())
                .createdAt(order.getCreatedAt())
                .paidAt(order.getPaidAt())
                .stubPaymentAvailable(stubPaymentAvailable && order.getStatus() == OrderStatus.PENDING)
                .build();
    }
}
