package com.deepflow.infra.achievement;

import com.deepflow.application.port.out.achievement.SessionTimeScheduleStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.DefaultTypedTuple;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Redis ZSET 기반 시간 칭호 예약 저장소
 *
 * 실행 시각(epoch millis)을 score 로 저장하고 Lua 스크립트로 만기 항목을 원자적으로 선점해
 * 여러 WAS 인스턴스가 동시에 폴링해도 같은 체크포인트가 중복 실행되지 않도록 보장
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisSessionTimeScheduleStore implements SessionTimeScheduleStore {

    static final String ZSET_KEY = "deep-flow:achievement:time-checks";
    static final String SESSION_KEY_PREFIX = "deep-flow:achievement:time-checks:session:";
    private static final Duration SESSION_INDEX_TTL = Duration.ofHours(6);

    // 만기된 예약 조회와 제거를 단일 원자 연산으로 묶어 다중 인스턴스 중복 실행 방지
    private static final DefaultRedisScript<List> POLL_DUE_SCRIPT = new DefaultRedisScript<>(
            """
            local items = redis.call('ZRANGEBYSCORE', KEYS[1], '-inf', ARGV[1], 'LIMIT', 0, tonumber(ARGV[2]))
            if #items > 0 then
                redis.call('ZREM', KEYS[1], unpack(items))
            end
            return items
            """,
            List.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void scheduleAll(Long userId, Long sessionId, long[] checkPointSeconds, Instant baseTime) {
        if (checkPointSeconds == null || checkPointSeconds.length == 0) {
            return;
        }

        Set<ZSetOperations.TypedTuple<String>> tuples = new HashSet<>(checkPointSeconds.length);
        String[] members = new String[checkPointSeconds.length];
        long baseMillis = baseTime.toEpochMilli();

        for (int i = 0; i < checkPointSeconds.length; i++) {
            long cp = checkPointSeconds[i];
            String member = encodeMember(userId, sessionId, cp);
            double executeAt = baseMillis + (cp * 1000L);
            tuples.add(new DefaultTypedTuple<>(member, executeAt));
            members[i] = member;
        }

        stringRedisTemplate.opsForZSet().add(ZSET_KEY, tuples);

        // 세션 종료가 다른 인스턴스로 들어와도 즉시 취소할 수 있도록 세션별 멤버 인덱스 유지
        String sessionKey = sessionIndexKey(sessionId);
        stringRedisTemplate.opsForSet().add(sessionKey, members);
        stringRedisTemplate.expire(sessionKey, SESSION_INDEX_TTL);
    }

    @Override
    public void cancelAll(Long sessionId) {
        String sessionKey = sessionIndexKey(sessionId);
        Set<String> members = stringRedisTemplate.opsForSet().members(sessionKey);
        if (members != null && !members.isEmpty()) {
            stringRedisTemplate.opsForZSet().remove(ZSET_KEY, members.toArray());
        }
        stringRedisTemplate.delete(sessionKey);
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<DueSessionTimeTask> pollDue(Instant now, int batchSize) {
        List<Object> rawItems = stringRedisTemplate.execute(
                POLL_DUE_SCRIPT,
                Collections.singletonList(ZSET_KEY),
                String.valueOf(now.toEpochMilli()),
                String.valueOf(batchSize)
        );
        if (rawItems == null || rawItems.isEmpty()) {
            return Collections.emptyList();
        }

        List<DueSessionTimeTask> tasks = new ArrayList<>(rawItems.size());
        for (Object item : rawItems) {
            String raw = String.valueOf(item);
            DueSessionTimeTask parsed = decodeMember(raw);
            if (parsed != null) {
                tasks.add(parsed);
            }
        }
        return tasks;
    }

    static String sessionIndexKey(Long sessionId) {
        return SESSION_KEY_PREFIX + sessionId;
    }

    static String encodeMember(Long userId, Long sessionId, long checkPointSeconds) {
        return userId + ":" + sessionId + ":" + checkPointSeconds;
    }

    static DueSessionTimeTask decodeMember(String raw) {
        String[] parts = raw.split(":");
        if (parts.length != 3) {
            log.warn("잘못된 시간 칭호 예약 포맷 무시: raw={}", raw);
            return null;
        }
        try {
            return new DueSessionTimeTask(
                    Long.parseLong(parts[0]),
                    Long.parseLong(parts[1]),
                    Long.parseLong(parts[2])
            );
        } catch (NumberFormatException e) {
            log.warn("시간 칭호 예약 파싱 실패 무시: raw={}", raw);
            return null;
        }
    }
}
