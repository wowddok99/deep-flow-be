package com.deepflow.infra.achievement;

import com.deepflow.application.port.out.achievement.SessionTimeScheduleStore.DueSessionTimeTask;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisSessionTimeScheduleStoreTest {

    @Test
    @SuppressWarnings("unchecked")
    void scheduleAll은_ZSET과_세션별_취소_인덱스를_함께_등록한다() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ZSetOperations<String, String> zSetOps = mock(ZSetOperations.class);
        SetOperations<String, String> setOps = mock(SetOperations.class);
        when(redisTemplate.opsForZSet()).thenReturn(zSetOps);
        when(redisTemplate.opsForSet()).thenReturn(setOps);

        RedisSessionTimeScheduleStore store = new RedisSessionTimeScheduleStore(redisTemplate);
        store.scheduleAll(5L, 99L, new long[]{10L, 300L}, Instant.ofEpochMilli(1_000_000L));

        verify(zSetOps).add(eq(RedisSessionTimeScheduleStore.ZSET_KEY), any(Set.class));
        verify(setOps).add(RedisSessionTimeScheduleStore.sessionIndexKey(99L), "5:99:10", "5:99:300");
        verify(redisTemplate).expire(eq(RedisSessionTimeScheduleStore.sessionIndexKey(99L)), any(Duration.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void cancelAll은_세션_인덱스의_모든_예약을_ZSET에서_제거하고_인덱스를_삭제한다() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ZSetOperations<String, String> zSetOps = mock(ZSetOperations.class);
        SetOperations<String, String> setOps = mock(SetOperations.class);
        when(redisTemplate.opsForZSet()).thenReturn(zSetOps);
        when(redisTemplate.opsForSet()).thenReturn(setOps);
        when(setOps.members(RedisSessionTimeScheduleStore.sessionIndexKey(99L)))
                .thenReturn(Set.of("5:99:10", "5:99:300"));

        RedisSessionTimeScheduleStore store = new RedisSessionTimeScheduleStore(redisTemplate);
        store.cancelAll(99L);

        verify(zSetOps).remove(eq(RedisSessionTimeScheduleStore.ZSET_KEY), any(Object[].class));
        verify(redisTemplate).delete(RedisSessionTimeScheduleStore.sessionIndexKey(99L));
    }

    @Test
    @SuppressWarnings("unchecked")
    void pollDue는_Lua_스크립트_결과를_파싱하고_잘못된_항목은_무시한다() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any()))
                .thenReturn(List.of("5:99:10", "invalid-format", "7:101:300"));

        RedisSessionTimeScheduleStore store = new RedisSessionTimeScheduleStore(redisTemplate);
        List<DueSessionTimeTask> tasks = store.pollDue(Instant.now(), 50);

        assertThat(tasks).containsExactly(
                new DueSessionTimeTask(5L, 99L, 10L),
                new DueSessionTimeTask(7L, 101L, 300L)
        );
    }
}
