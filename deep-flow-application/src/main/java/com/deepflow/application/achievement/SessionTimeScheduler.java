package com.deepflow.application.achievement;

import com.deepflow.application.port.out.achievement.SessionTimeScheduleStore;
import com.deepflow.application.port.out.achievement.SessionTimeScheduleStore.DueSessionTimeTask;
import com.deepflow.application.port.out.notification.AchievementNotifier;
import com.deepflow.domain.achievement.Achievement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * 세션 시작 시 시간 기반 칭호 체크를 외부 지연 저장소에 예약하고 만기 시점에 평가
 *
 * JVM 메모리 대신 외부 저장소를 사용해 다중 WAS 환경에서도 세션 시작·종료 인스턴스가 달라도
 * 예약 취소와 실시간 칭호 평가가 누락되지 않도록 보장
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionTimeScheduler {

    private final AchievementService achievementService;
    private final AchievementNotifier achievementNotifier;
    private final SessionTimeScheduleStore scheduleStore;

    private static final int POLL_BATCH_SIZE = 50;

    static final long[] CHECK_POINTS = {
            10,      // D-00
            300,     // D-01 (5분)
            900,     // D-02 (15분)
            1_800,   // D-03 (30분)
            3_600,   // D-04 (1시간)
            7_200,   // D-05 (2시간)
            10_800,  // D-06 (3시간)
            14_400,  // D-07 (4시간)
            18_000,  // D-08 (5시간)
    };

    /**
     * 세션의 시간 칭호 체크포인트를 현재 시각 기준으로 예약
     */
    public void scheduleForSession(Long userId, Long sessionId) {
        try {
            scheduleStore.scheduleAll(userId, sessionId, CHECK_POINTS, Instant.now());
            log.debug("시간 칭호 체크 예약: sessionId={}, checkPoints={}개", sessionId, CHECK_POINTS.length);
        } catch (Exception e) {
            // 예약 실패가 세션 시작 본 흐름을 막지 않도록 경고만 남김 (종료 시 재평가로 보완)
            log.warn("시간 칭호 체크 예약 실패: sessionId={}, msg={}", sessionId, e.getMessage());
        }
    }

    /**
     * 세션 종료 또는 삭제 시 남아 있는 시간 칭호 체크 예약을 취소
     */
    public void cancelForSession(Long sessionId) {
        try {
            scheduleStore.cancelAll(sessionId);
            log.debug("시간 칭호 체크 취소: sessionId={}", sessionId);
        } catch (Exception e) {
            log.warn("시간 칭호 체크 취소 실패: sessionId={}, msg={}", sessionId, e.getMessage());
        }
    }

    /**
     * 만기된 시간 칭호 체크 예약을 주기적으로 선점해 평가
     */
    @Scheduled(fixedDelay = 2000L)
    public void processDueChecks() {
        List<DueSessionTimeTask> dueTasks;
        try {
            dueTasks = scheduleStore.pollDue(Instant.now(), POLL_BATCH_SIZE);
        } catch (Exception e) {
            log.warn("시간 칭호 예약 조회 실패: {}", e.getMessage());
            return;
        }

        for (DueSessionTimeTask task : dueTasks) {
            checkAchievement(task.userId(), task.sessionId());
        }
    }

    private void checkAchievement(Long userId, Long sessionId) {
        try {
            List<Achievement> granted = achievementService.checkAndGrant(
                    userId, sessionId, TriggerType.TIME_CHECK);

            if (!granted.isEmpty()) {
                achievementNotifier.notifyNewAchievements(userId, granted);
                log.info("실시간 시간 칭호 달성: userId={}, achievements={}",
                        userId, granted.stream().map(Achievement::getCode).toList());
            }
        } catch (Exception e) {
            log.error("Time check failed: sessionId={}", sessionId, e);
        }
    }
}
