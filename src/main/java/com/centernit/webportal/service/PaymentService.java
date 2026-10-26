package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.payment.OrderDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.ForbiddenException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.OrderStatus;
import com.centernit.webportal.model.PaymentProvider;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.CourseOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Покупка курсов.
 * <p>
 * Сумма всегда берётся из цены курса на сервере — клиент её не передаёт.
 * Статус PAID ставится только платёжной системой (колбэк Kaspi) или, в режиме заглушки,
 * тестовой кнопкой. После оплаты студент зачисляется на курс (создаётся запись прогресса).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String INVOICE_ALPHABET = "0123456789";
    private static final int INVOICE_LENGTH = 10;

    private final CourseOrderRepository orderRepository;
    private final CourseAccessService accessService;
    private final LocalizedContentService localizedContent;
    private final NotificationService notificationService;
    private final AppProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** Создаёт заказ или возвращает уже открытый (повторное нажатие «Купить» не плодит заказы). */
    @Transactional
    public OrderDTO createOrder(User user, Long subjectId, Language language) {
        Subject subject = accessService.getSubject(subjectId);
        if (subject.isFree()) {
            throw new BadRequestException("Курс бесплатный — оплата не требуется");
        }
        if (accessService.hasAccess(user, subject)) {
            throw new ConflictException("Курс уже доступен");
        }

        CourseOrder order = orderRepository
                .findFirstByUserIdAndSubjectIdAndStatusOrderByCreatedAtDesc(user.getId(), subjectId, OrderStatus.PENDING)
                .filter(existing -> existing.getAmount().compareTo(subject.getPrice()) == 0)
                .orElseGet(() -> newOrder(user, subject));
        return toDto(order, language);
    }

    @Transactional(readOnly = true)
    public OrderDTO getOrder(User user, Long orderId, Language language) {
        return toDto(getOwnOrder(user, orderId), language);
    }

    @Transactional(readOnly = true)
    public List<OrderDTO> getOrders(User user, Language language) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(order -> toDto(order, language))
                .collect(Collectors.toList());
    }

    /** Режим заглушки: имитация успешной оплаты. В проде выключено (app.payment.kaspi.stub-enabled=false). */
    @Transactional
    public OrderDTO payWithStub(User user, Long orderId, Language language) {
        if (!properties.getPayment().getKaspi().isStubEnabled()) {
            throw new ForbiddenException("Тестовая оплата отключена");
        }
        CourseOrder order = getOwnOrder(user, orderId);
        markPaid(order, "STUB-" + order.getExternalTransactionId());
        return toDto(order, language);
    }

    /** Подтверждение оплаты платёжной системой. Идемпотентно: повтор с тем же txnId ничего не меняет. */
    @Transactional
    public CourseOrder markPaid(CourseOrder order, String providerTransactionId) {
        if (order.getStatus() == OrderStatus.PAID) {
            return order;
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Заказ не ожидает оплаты");
        }
        order.setStatus(OrderStatus.PAID);
        order.setProviderTransactionId(providerTransactionId);
        order.setPaidAt(LocalDateTime.now(clock));
        accessService.enroll(order.getUser(), order.getSubject());
        notificationService.notify(order.getUser(), NotificationType.PAYMENT_CONFIRMED,
                order.getSubject().getTitle(), "/course/" + order.getSubject().getId());
        log.info("Order paid: order={}, user={}, subject={}, amount={}",
                order.getId(), order.getUser().getId(), order.getSubject().getId(), order.getAmount());
        return order;
    }

    private CourseOrder newOrder(User user, Subject subject) {
        CourseOrder order = new CourseOrder();
        order.setUser(user);
        order.setSubject(subject);
        order.setAmount(subject.getPrice());
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentSystem(PaymentProvider.KASPI);
        order.setExternalTransactionId(generateInvoiceNumber());
        order.setCreatedAt(LocalDateTime.now(clock));
        CourseOrder saved = orderRepository.save(order);
        log.info("Order created: order={}, user={}, subject={}, amount={}",
                saved.getId(), user.getId(), subject.getId(), saved.getAmount());
        return saved;
    }

    /** Числовой номер счёта — его удобно продиктовать/ввести в Kaspi. */
    private String generateInvoiceNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            StringBuilder sb = new StringBuilder(INVOICE_LENGTH);
            for (int i = 0; i < INVOICE_LENGTH; i++) {
                sb.append(INVOICE_ALPHABET.charAt(random.nextInt(INVOICE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (orderRepository.findByExternalTransactionId(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Не удалось сгенерировать номер счёта");
    }

    private CourseOrder getOwnOrder(User user, Long orderId) {
        return orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new NotFoundException("Заказ не найден"));
    }

    private OrderDTO toDto(CourseOrder order, Language language) {
        String title = localizedContent.subjectTitle(order.getSubject(), language);
        return OrderDTO.from(order, title, properties.getPayment().getKaspi().isStubEnabled());
    }

    /** Нужен колбэку Kaspi: сверка суммы. */
    public static boolean amountMatches(CourseOrder order, BigDecimal sum) {
        return sum != null && order.getAmount().compareTo(sum) == 0;
    }
}
