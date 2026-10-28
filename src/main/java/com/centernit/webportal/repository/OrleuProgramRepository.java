package com.centernit.webportal.repository;

import com.centernit.webportal.model.OrleuProgram;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrleuProgramRepository extends JpaRepository<OrleuProgram, Long> {
    List<OrleuProgram> findAllByOrderBySubjectRuAscNameAsc();
}
