package com.deepflow.application.achievement;

import com.deepflow.application.port.out.achievement.SessionTimeScheduleStore;
import com.deepflow.application.port.out.achievement.SessionTimeScheduleStore.DueSessionTimeTask;
import com.deepflow.application.port.out.notification.AchievementNotifier;
import com.deepflow.domain.achievement.Achievement;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionTimeSchedulerTest {

    @Test
    void 세션_시작_시_외부_저장소에_체크포인트들을_예약한다() {
        AchievementService achievementService = mock(AchievementService.class);
        AchievementNotifier notifier = mock(AchievementNotifier.class);
        SessionTimeScheduleStore store = mock(SessionTimeScheduleStore.class);

        SessionTimeScheduler scheduler = new SessionTimeScheduler(achievementService, notifier, store);
        scheduler.scheduleForSession(1L, 100L);

        verify(store).scheduleAll(eq(1L), eq(100L), eq(SessionTimeScheduler.CHECK_POINTS), any(Instant.class));
    }

    @Test
    void 세션_종료_시_외부_저장소에서_예약을_취소한다() {
        AchievementService achievementService = mock(AchievementService.class);
        AchievementNotifier notifier = mock(AchievementNotifier.class);
        SessionTimeScheduleStore store = mock(SessionTimeScheduleStore.class);

        SessionTimeScheduler scheduler = new SessionTimeScheduler(achievementService, notifier, store);
        scheduler.cancelForSession(100L);

        verify(store).cancelAll(100L);
    }

    @Test
    void 만기_작업을_폴링해_칭호_달성_시_알림을_전송한다() {
        AchievementService achievementService = mock(AchievementService.class);
        AchievementNotifier notifier = mock(AchievementNotifier.class);
        SessionTimeScheduleStore store = mock(SessionTimeScheduleStore.class);

        Achievement granted = mock(Achievement.class);
        when(granted.getCode()).thenReturn("D-00");
        when(store.pollDue(any(Instant.class), anyInt())).thenReturn(List.of(
                new DueSessionTimeTask(1L, 100L, 10L),
                new DueSessionTimeTask(2L, 200L, 300L)
        ));
        when(achievementService.checkAndGrant(1L, 100L, TriggerType.TIME_CHECK)).thenReturn(List.of(granted));
        when(achievementService.checkAndGrant(2L, 200L, TriggerType.TIME_CHECK)).thenReturn(List.of());

        SessionTimeScheduler scheduler = new SessionTimeScheduler(achievementService, notifier, store);
        scheduler.processDueChecks();

        verify(notifier).notifyNewAchievements(1L, List.of(granted));
        verify(notifier, never()).notifyNewAchievements(eq(2L), any());
    }
}
