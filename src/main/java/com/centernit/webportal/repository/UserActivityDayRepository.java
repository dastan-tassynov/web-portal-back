package com.centernit.webportal.repository;

import com.centernit.webportal.model.UserActivityDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface UserActivityDayRepository extends JpaRepository<UserActivityDay, Long> {
    boolean existsByUserIdAndDay(Long userId, LocalDate day);

    /** Дни активности с указанной даты, от новых к старым. */
    List<UserActivityDay> findByUserIdAndDayGreaterThanEqualOrderByDayDesc(Long userId, LocalDate from);
}
