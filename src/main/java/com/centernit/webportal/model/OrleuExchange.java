package com.centernit.webportal.model;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Журнал обмена с Өрлеу: что сайт отправил и что Өрлеу ответил. Виден администратору в разделе «Өрлеу (LMS)».
 * Токен не сохраняется (он в заголовке, а здесь только адрес и тело запроса).
 */
@Entity
@Table(name = "portal_orleu_exchanges", indexes = @Index(name = "idx_orleu_exchange_cert", columnList = "certificate_id"))
@Getter
@Setter
public class OrleuExchange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "certificate_id")
    private Certificate certificate;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** IMPORT — новая запись, UPDATE — обновление ФИО. */
    @Column(length = 20, nullable = false)
    private String action;

    @Column(length = 10)
    private String method;

    @Column(length = 500)
    private String url;

    @Column(columnDefinition = "TEXT")
    private String requestBody;

    /** HTTP-код ответа; 0 — ответа не было (нет связи). */
    private Integer httpStatus;

    @Column(columnDefinition = "TEXT")
    private String responseBody;

    /** OK, DUPLICATE, REJECTED, UNAUTHORIZED, SERVER_ERROR, NETWORK. */
    @Column(length = 20)
    private String outcome;

    @Column(length = 1000)
    private String message;
}
