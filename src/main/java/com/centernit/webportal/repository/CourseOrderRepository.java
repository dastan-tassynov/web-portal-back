package com.centernit.webportal.repository;

import com.centernit.webportal.model.CourseOrder;
import com.centernit.webportal.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseOrderRepository extends JpaRepository<CourseOrder, Long> {
    Optional<CourseOrder> findFirstByUserIdAndSubjectIdAndStatusOrderByCreatedAtDesc(
            Long userId, Long subjectId, OrderStatus status);

    Optional<CourseOrder> findByExternalTransactionId(String externalTransactionId);

    Optional<CourseOrder> findByProviderTransactionId(String providerTransactionId);

    Optional<CourseOrder> findByIdAndUserId(Long id, Long userId);

    List<CourseOrder> findByUserIdOrderByCreatedAtDesc(Long userId);
}
