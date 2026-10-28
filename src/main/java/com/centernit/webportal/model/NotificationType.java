package com.centernit.webportal.model;

/** Тип уведомления. Текст на нужном языке собирает фронтенд по ключу NOTIF_<TYPE>. */
public enum NotificationType {
    PAYMENT_CONFIRMED,
    CERTIFICATE_ISSUED,
    APPLICATION_APPROVED,
    APPLICATION_REJECTED,
    /** Оплачено участие в конкурсе; param — «номинация, №001». */
    CONTEST_REGISTERED,
    PAYMENT_FAILED,
    NAME_CHANGE_APPROVED,
    NAME_CHANGE_REJECTED,
    /** Попытки теста закончились; param — название курса. */
    QUIZ_LOCKED,
    /** Администратор открыл новые попытки; param — название курса. */
    QUIZ_UNLOCKED,
    /** Объявление от администрации (рассылка); param — текст. */
    ANNOUNCEMENT
}
