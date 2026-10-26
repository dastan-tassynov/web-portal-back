package com.centernit.webportal.service;
import com.centernit.webportal.model.*;
import com.centernit.webportal.repository.CourseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class HalykPayService {
    private final CourseOrderRepository orderRepository;

    public HalykPayService(CourseOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    // Создание предварительного заказа и подготовка параметров для виджета Halyk
    @Transactional
    public Map<String, Object> prepareHalykPayment(User user, Subject subject, BigDecimal amount) {

        // Если уже есть оплаченный заказ — не создаем новый
        orderRepository.findByUserIdAndSubjectIdAndStatus(user.getId(), subject.getId(), "PAID")
                .ifPresent(o -> { throw new IllegalStateException("Курс уже куплен"); });

        // Создаем новый pending-заказ в нашей БД
        CourseOrder order = new CourseOrder();
        order.setUser(user);
        order.setSubject(subject);
        order.setAmount(amount);
        order.setStatus("PENDING");
        order.setPaymentSystem("HALYK");
        // Генерируем уникальный InvoiceId для платежной системы Halyk
        order.setExternalTransactionId("HLK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setCreatedAt(LocalDateTime.now());

        orderRepository.save(order);

        // Формируем параметры, которые требует payment-api.js на фронтенде
        Map<String, Object> payParams = new HashMap<>();
        payParams.put("invoiceId", order.getExternalTransactionId());
        payParams.put("amount", order.getAmount().toString());
        payParams.put("currency", "KZT");
        payParams.put("description", "Оплата курса: " + subject.getTitle());
        payParams.put("phone", user.getPhoneNumber());
        payParams.put("email", user.getUsername()); // ИИН или email

        return payParams;
    }

    // Вебхук / Обратный вызов от Народного Банка (Callback Registry)
    @Transactional
    public void confirmHalykPayment(String invoiceId, String bankTxId, String status) {
        CourseOrder order = orderRepository.findByExternalTransactionId(invoiceId)
                .orElseThrow(() -> new RuntimeException("Заказ не найден в системе qPortal"));

        if ("payment".equalsIgnoreCase(status) || "success".equalsIgnoreCase(status)) {
            order.setStatus("PAID");
            order.setPaidAt(LocalDateTime.now());
            // Дополнительно можно сохранить ID транзакции самого банка для сверки реестров
            orderRepository.save(order);
        } else {
            order.setStatus("FAILED");
            orderRepository.save(order);
        }
    }
}
