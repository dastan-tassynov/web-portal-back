package com.centernit.webportal.service;

import com.centernit.webportal.model.User;
import com.centernit.webportal.model.UserActivityDay;
import com.centernit.webportal.repository.UserActivityDayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Учебная активность по дням: «серия дней» и «моя неделя» на главной кабинета. */
@Service
@RequiredArgsConstructor
public class ActivityService {

    /** Сколько дней назад смотрим, считая серию. Длиннее серии не показываем. */
    private static final int MAX_STREAK_LOOKBACK = 366;

    private final UserActivityDayRepository repository;
    private final Clock clock;

    /** Отметить, что пользователь сегодня учился. Идемпотентно. */
    @Transactional(propagation = Propagation.REQUIRED)
    public void recordToday(User user) {
        LocalDate today = LocalDate.now(clock);
        if (!repository.existsByUserIdAndDay(user.getId(), today)) {
            UserActivityDay day = new UserActivityDay();
            day.setUser(user);
            day.setDay(today);
            repository.save(day);
        }
    }

    @Transactional(readOnly = true)
    public Set<LocalDate> activeDaysSince(User user, LocalDate from) {
        return repository.findByUserIdAndDayGreaterThanEqualOrderByDayDesc(user.getId(), from).stream()
                .map(UserActivityDay::getDay)
                .collect(Collectors.toSet());
    }

    /**
     * Серия: сколько дней подряд пользователь учился, заканчивая сегодня
     * (или вчера — серия не обнуляется, пока сегодняшний день не закончился).
     */
    static int streak(Set<LocalDate> activeDays, LocalDate today) {
        LocalDate cursor = activeDays.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (activeDays.contains(cursor) && streak < MAX_STREAK_LOOKBACK) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    /** Понедельник–воскресенье текущей недели. */
    static List<LocalDate> currentWeek(LocalDate today) {
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<LocalDate> days = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            days.add(monday.plusDays(i));
        }
        return days;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    static int lookbackDays() {
        return MAX_STREAK_LOOKBACK;
    }
}
