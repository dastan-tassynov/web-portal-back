package com.centernit.webportal.service;

import com.centernit.webportal.repository.CourseOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Номер счёта: 10 цифр. Halyk принимает invoiceId из 6–15 цифр, Kaspi — как «лицевой счёт».
 */
@Component
@RequiredArgsConstructor
public class InvoiceNumberGenerator {

    private static final int LENGTH = 10;

    private final CourseOrderRepository orderRepository;
    private final SecureRandom random = new SecureRandom();

    public String next() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder(LENGTH);
            sb.append(1 + random.nextInt(9)); // без ведущего нуля
            for (int i = 1; i < LENGTH; i++) {
                sb.append(random.nextInt(10));
            }
            String candidate = sb.toString();
            if (orderRepository.findByExternalTransactionId(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Не удалось сгенерировать номер счёта");
    }
}
