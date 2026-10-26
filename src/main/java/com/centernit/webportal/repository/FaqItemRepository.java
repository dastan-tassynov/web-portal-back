package com.centernit.webportal.repository;

import com.centernit.webportal.model.FaqItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FaqItemRepository extends JpaRepository<FaqItem, Long> {
    List<FaqItem> findAllByOrderBySortOrderAscIdAsc();
}
