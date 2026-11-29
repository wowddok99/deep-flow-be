package com.deepflow.application.port.out.achievement;

import java.time.Instant;
import java.util.List;

/**
 * 시간 기반 칭호 체크 예약을 외부 저장소에 보관하고 만기 작업을 조회하는 포트
 *
 * 다중 WAS 환경에서 세션 시작과 종료가 서로 다른 인스턴스로 라우팅돼도
 * 예약 취소와 만기 실행이 누락되지 않도록 JVM 외부 상태 저장소로 분리
 */
public interface SessionTimeScheduleStore {

    record DueSessionTimeTask(Long userId, Long sessionId, long checkPointSeconds) {}

    void scheduleAll(Long userId, Long sessionId, long[] checkPointSeconds, Instant baseTime);

    void cancelAll(Long sessionId);

    List<DueSessionTimeTask> pollDue(Instant now, int batchSize);
}
