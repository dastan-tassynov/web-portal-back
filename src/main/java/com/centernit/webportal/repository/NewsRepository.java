package com.centernit.webportal.repository;

import com.centernit.webportal.model.News;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NewsRepository extends JpaRepository<News, Long> {
    Page<News> findByPublishedTrueOrderByPublishedAtDesc(Pageable pageable);

    Optional<News> findByIdAndPublishedTrue(Long id);

    List<News> findAllByOrderByPublishedAtDesc();

    @Modifying
    @Query("update News n set n.views = n.views + 1 where n.id = :id")
    void incrementViews(@Param("id") Long id);
}
