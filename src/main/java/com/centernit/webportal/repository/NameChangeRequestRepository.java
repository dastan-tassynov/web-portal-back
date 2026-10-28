package com.centernit.webportal.repository;

import com.centernit.webportal.model.ApplicationStatus;
import com.centernit.webportal.model.NameChangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NameChangeRequestRepository extends JpaRepository<NameChangeRequest, Long> {
    Optional<NameChangeRequest> findFirstByUserIdAndStatusOrderByCreatedAtDesc(Long userId, ApplicationStatus status);

    @Query("select r from NameChangeRequest r join fetch r.user where r.status = :status order by r.createdAt")
    List<NameChangeRequest> findByStatusWithUser(@Param("status") ApplicationStatus status);
}
