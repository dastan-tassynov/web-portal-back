package com.centernit.webportal.repository;

import com.centernit.webportal.model.SurveyAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SurveyAnswerRepository extends JpaRepository<SurveyAnswer, Long> {
    List<SurveyAnswer> findByUserId(Long userId);

    @Query("select a from SurveyAnswer a join fetch a.user u order by u.id")
    List<SurveyAnswer> findAllWithUsers();
}
