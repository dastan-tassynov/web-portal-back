package com.centernit.webportal.repository;

import com.centernit.webportal.model.OrleuExchange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrleuExchangeRepository extends JpaRepository<OrleuExchange, Long> {

    List<OrleuExchange> findTop20ByCertificateIdOrderByCreatedAtDesc(Long certificateId);
}
