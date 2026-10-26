package com.centernit.webportal.model;

/** Тип уведомления. Текст на нужном языке собирает фронтенд по ключу NOTIF_<TYPE>. */
public enum NotificationType {
    PAYMENT_CONFIRMED,
    CERTIFICATE_ISSUED,
    APPLICATION_APPROVED,
    APPLICATION_REJECTED
}
