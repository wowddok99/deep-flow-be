package com.deepflow.infra.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SseEmitterManagerTest {

    @Test
    void send는_Redis_PubSub_토픽으로_이벤트를_발행한다() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        SseEmitterManager manager = new SseEmitterManager(redisTemplate, new ObjectMapper());

        manager.send(42L, SseEmitterManager.Channel.ACHIEVEMENT, "achievement", Map.of("code", "F-01"));

        verify(redisTemplate).convertAndSend(
                eq(SseEmitterManager.PUBSUB_TOPIC),
                contains("\"userId\":42")
        );
    }

    @Test
    void Redis_발행_실패_시_예외를_전파하지_않고_로컬_폴백으로_처리한다() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        doThrow(new RuntimeException("redis down"))
                .when(redisTemplate).convertAndSend(eq(SseEmitterManager.PUBSUB_TOPIC), contains("\"userId\":7"));

        SseEmitterManager manager = new SseEmitterManager(redisTemplate, new ObjectMapper());
        SseEmitter emitter = manager.connect(7L, SseEmitterManager.Channel.CREW_PRESENCE);

        assertThat(emitter).isNotNull();
        manager.send(7L, SseEmitterManager.Channel.CREW_PRESENCE, "crew-presence", Map.of("status", "ONGOING"));
        assertThat(manager.isConnected(7L, SseEmitterManager.Channel.CREW_PRESENCE)).isTrue();
    }

    @Test
    void PubSub_구독_메시지를_역직렬화해_로컬_연결에_전달한다() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        SseEmitterManager manager = new SseEmitterManager(redisTemplate, new ObjectMapper());
        manager.connect(9L, SseEmitterManager.Channel.COMMENT_NOTIFICATION);

        String payload = "{\"userId\":9,\"channel\":\"COMMENT_NOTIFICATION\",\"eventName\":\"comment-notification\",\"data\":{\"id\":1}}";
        manager.handlePubSubMessage(payload);

        assertThat(manager.isConnected(9L, SseEmitterManager.Channel.COMMENT_NOTIFICATION)).isTrue();
    }
}
