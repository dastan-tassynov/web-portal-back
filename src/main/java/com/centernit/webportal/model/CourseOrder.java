package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Заказ на покупку курса. Сумма фиксируется на сервере из цены курса в момент создания заказа.
 */
@Entity
@Table(name = "portal_orders")
@Getter
@Setter
public class CourseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    private PaymentProvider paymentSystem;

    /**
     * Наш номер счёта (то, что пользователь вводит/видит в Kaspi как «лицевой счёт»).
     * Имя колонки сохранено для совместимости со старой схемой.
     */
    @Column(unique = true)
    private String externalTransactionId;

    /** ID транзакции на стороне платёжной системы (txn_id у Kaspi). */
    @Column(unique = true)
    private String providerTransactionId;

    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
}
