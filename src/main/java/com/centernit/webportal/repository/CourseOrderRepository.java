package com.centernit.webportal.repository;

import com.centernit.webportal.model.CourseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface CourseOrderRepository extends JpaRepository<CourseOrder, Long>{
    Optional<CourseOrder> findByUserIdAndSubjectIdAndStatus(Long userId, Long subjectId, String status);
    Optional<CourseOrder> findByExternalTransactionId(String externalTransactionId);
}
