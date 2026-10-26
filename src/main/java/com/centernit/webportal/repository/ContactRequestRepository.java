package com.centernit.webportal.repository;

import com.centernit.webportal.model.ContactRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactRequestRepository extends JpaRepository<ContactRequest, Long> {
    List<ContactRequest> findTop200ByOrderByCreatedAtDesc();
}
