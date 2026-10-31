package com.centernit.webportal.service;

import com.centernit.webportal.common.Language;
import com.centernit.webportal.config.AppProperties;
import com.centernit.webportal.dto.payment.OrderDTO;
import com.centernit.webportal.exception.BadRequestException;
import com.centernit.webportal.exception.ConflictException;
import com.centernit.webportal.exception.ForbiddenException;
import com.centernit.webportal.exception.NotFoundException;
import com.centernit.webportal.model.Contest;
import com.centernit.webportal.model.ContestNomination;
import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.NotificationType;
import com.centernit.webportal.model.OrderStatus;
import com.centernit.webportal.model.PaymentProvider;
import com.centernit.webportal.model.Subject;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.ContestEntryRepository;
import com.centernit.webportal.repository.ContestNominationRepository;
import com.centernit.webportal.repository.CourseOrderRepository;
import com.centernit.webportal.repository.LessonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Заказы: покупка курсов и участие в конкурсах.
 * <p>
 * Сумма всегда берётся на сервере (цена курса или конкурса) — клиент её не передаёт.
 * Статус PAID ставит только платёжная система (Halyk — по проверке статуса в банке, Kaspi — колбэком)
 * или, в режиме заглушки, тестовая кнопка. После оплаты курса студент зачисляется на курс,
 * после оплаты конкурса — регистрируется участником номинации.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final CourseOrderRepository orderRepository;
    private final CourseAccessService accessService;
    private final LessonRepository lessonRepository;
    private final LocalizedContentService localizedContent;
    private final NotificationService notificationService;
    private final ContestNominationRepository nominationRepository;
    private final ContestEntryRepository entryRepository;
    private final ContestEntryRegistrar contestRegistrar;
    private final InvoiceNumberGenerator invoiceNumbers;
    private final AppProperties properties;
    private final Clock clock;

    /** Создаёт заказ на курс или возвращает уже открытый (повторное нажатие «Купить» не плодит заказы). */
    @Transactional
    public OrderDTO createOrder(User user, Long subjectId, Language language) {
        Subject subject = accessService.getSubject(subjectId);
        if (subject.isFree()) {
            throw new BadRequestException("Курс бесплатный — оплата не требуется");
        }
        if (accessService.hasAccess(user, subject)) {
            throw new ConflictException("Курс уже доступен");
        }
        if (lessonRepository.countBySubjectId(subjectId) == 0) {
            // курс из Өрлеу заведён автоматически, но ещё не наполнен — не продаём пустой курс
            throw new ConflictException("Курс ещё готовится — материалы скоро появятся");
        }

        CourseOrder order = orderRepository
                .findFirstByUserIdAndSubjectIdAndStatusOrderByCreatedAtDesc(user.getId(), subjectId, OrderStatus.PENDING)
                .filter(existing -> existing.getAmount().compareTo(subject.getPrice()) == 0)
                .orElseGet(() -> {
                    CourseOrder created = baseOrder(user, subject.getPrice());
                    created.setSubject(subject);
                    return save(created);
                });
        return toDto(order, language);
    }

    /** Заказ на участие в номинации конкурса. */
    @Transactional
    public OrderDTO createContestOrder(User user, Long nominationId, Language language) {
        ContestNomination nomination = nominationRepository.findById(nominationId)
                .orElseThrow(() -> new NotFoundException("Номинация не найдена"));
        Contest contest = nomination.getContest();
        if (!contest.isActive()) {
            throw new BadRequestException("Приём заявок на конкурс закрыт");
        }
        if (entryRepository.existsByUserIdAndNominationId(user.getId(), nominationId)) {
            throw new ConflictException("Вы уже участвуете в этой номинации");
        }
        if (contest.getPrice() == null || contest.getPrice().signum() <= 0) {
            throw new BadRequestException("Участие бесплатное — оплата не требуется");
        }

        CourseOrder order = orderRepository
                .findFirstByUserIdAndNominationIdAndStatusOrderByCreatedAtDesc(user.getId(), nominationId, OrderStatus.PENDING)
                .filter(existing -> existing.getAmount().compareTo(contest.getPrice()) == 0)
                .orElseGet(() -> {
                    CourseOrder created = baseOrder(user, contest.getPrice());
                    created.setNomination(nomination);
                    return save(created);
                });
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

    /** Подтверждение оплаты платёжной системой. Идемпотентно: повтор ничего не меняет. */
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

        if (order.getSubject() != null) {
            accessService.enroll(order.getUser(), order.getSubject());
            notificationService.notify(order.getUser(), NotificationType.PAYMENT_CONFIRMED,
                    order.getSubject().getTitle(), "/courses/" + order.getSubject().getId());
        } else if (order.getNomination() != null) {
            contestRegistrar.register(order.getUser(), order.getNomination(), order);
        }
        log.info("Order paid: order={}, user={}, amount={}", order.getId(), order.getUser().getId(), order.getAmount());
        return order;
    }

    /** Банк отклонил оплату: заказ закрывается, при следующей попытке создастся новый. */
    @Transactional
    public void markFailed(CourseOrder order) {
        if (order.getStatus() != OrderStatus.PENDING) {
            return;
        }
        order.setStatus(OrderStatus.FAILED);
        notificationService.notify(order.getUser(), NotificationType.PAYMENT_FAILED, titleRu(order), null);
        log.info("Order failed: order={}", order.getId());
    }

    public CourseOrder getOwnOrder(User user, Long orderId) {
        return orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new NotFoundException("Заказ не найден"));
    }

    public OrderDTO toDto(CourseOrder order, Language language) {
        return OrderDTO.from(order, title(order, language),
                properties.getPayment().getKaspi().isStubEnabled(),
                properties.getPayment().getHalyk().isConfigured());
    }

    public String title(CourseOrder order, Language language) {
        if (order.getSubject() != null) {
            return localizedContent.subjectTitle(order.getSubject(), language);
        }
        ContestNomination nomination = order.getNomination();
        Contest contest = nomination.getContest();
        return language == Language.KZ
                ? contest.getTitleKz() + " — " + nomination.getTitleKz()
                : contest.getTitleRu() + " — " + nomination.getTitleRu();
    }

    private String titleRu(CourseOrder order) {
        return order.getSubject() != null ? order.getSubject().getTitle() : order.getNomination().getTitleRu();
    }

    private CourseOrder baseOrder(User user, BigDecimal amount) {
        CourseOrder order = new CourseOrder();
        order.setUser(user);
        order.setAmount(amount);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentSystem(properties.getPayment().getHalyk().isConfigured()
                ? PaymentProvider.HALYK : PaymentProvider.KASPI);
        order.setExternalTransactionId(invoiceNumbers.next());
        order.setCreatedAt(LocalDateTime.now(clock));
        return order;
    }

    private CourseOrder save(CourseOrder order) {
        CourseOrder saved = orderRepository.save(order);
        log.info("Order created: order={}, user={}, amount={}", saved.getId(), saved.getUser().getId(), saved.getAmount());
        return saved;
    }

    /** Нужен колбэку Kaspi: сверка суммы. */
    public static boolean amountMatches(CourseOrder order, BigDecimal sum) {
        return sum != null && order.getAmount().compareTo(sum) == 0;
    }
}
