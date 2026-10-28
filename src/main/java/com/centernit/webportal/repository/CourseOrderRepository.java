package com.centernit.webportal.repository;

import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.OrderStatus;
import com.centernit.webportal.model.PaymentProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CourseOrderRepository extends JpaRepository<CourseOrder, Long> {
    Optional<CourseOrder> findFirstByUserIdAndSubjectIdAndStatusOrderByCreatedAtDesc(
            Long userId, Long subjectId, OrderStatus status);

    Optional<CourseOrder> findByExternalTransactionId(String externalTransactionId);

    Optional<CourseOrder> findByProviderTransactionId(String providerTransactionId);

    Optional<CourseOrder> findByIdAndUserId(Long id, Long userId);

    List<CourseOrder> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<CourseOrder> findFirstByUserIdAndNominationIdAndStatusOrderByCreatedAtDesc(
            Long userId, Long nominationId, OrderStatus status);

    /** Заказы Halyk, по которым пользователь ушёл на оплату недавно, — их статус опрашиваем в банке. */
    List<CourseOrder> findByStatusAndPaymentSystemAndPaymentStartedAtAfter(
            OrderStatus status, PaymentProvider paymentSystem, LocalDateTime startedAfter);
}
