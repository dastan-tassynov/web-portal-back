package com.centernit.webportal.repository;

import com.centernit.webportal.model.Contest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContestRepository extends JpaRepository<Contest, Long> {
    List<Contest> findByActiveTrueOrderByCreatedAtDesc();

    List<Contest> findAllByOrderByCreatedAtDesc();
}
