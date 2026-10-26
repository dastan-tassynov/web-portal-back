package com.centernit.webportal.repository;

import com.centernit.webportal.model.Direction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DirectionRepository extends JpaRepository<Direction, Long> {
    List<Direction> findAllByOrderBySortOrderAscIdAsc();
}
