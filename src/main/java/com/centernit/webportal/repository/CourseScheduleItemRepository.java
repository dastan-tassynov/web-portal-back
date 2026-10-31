package com.centernit.webportal.repository;

import com.centernit.webportal.model.CourseScheduleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CourseScheduleItemRepository extends JpaRepository<CourseScheduleItem, Long> {

    List<CourseScheduleItem> findBySubjectIdOrderByStartsAtAsc(Long subjectId);

    @Query("select s from CourseScheduleItem s join fetch s.subject where s.subject.id in :ids order by s.startsAt")
    List<CourseScheduleItem> findBySubjectIds(@Param("ids") Collection<Long> subjectIds);

    @Modifying
    @Query("delete from CourseScheduleItem s where s.subject.id = :subjectId")
    void deleteBySubjectId(@Param("subjectId") Long subjectId);
}
