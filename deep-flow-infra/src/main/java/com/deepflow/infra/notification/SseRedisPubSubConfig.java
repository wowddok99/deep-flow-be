package com.deepflow.infra.notification;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import java.nio.charset.StandardCharsets;

/**
 * 다중 인스턴스 SSE 전파를 위한 Redis Pub/Sub 구독 컨테이너 구성
 */
@Configuration
public class SseRedisPubSubConfig {

    @Bean
    public RedisMessageListenerContainer sseRedisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            SseEmitterManager sseEmitterManager
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(
                (message, pattern) -> sseEmitterManager.handlePubSubMessage(
                        new String(message.getBody(), StandardCharsets.UTF_8)),
                new ChannelTopic(SseEmitterManager.PUBSUB_TOPIC)
        );
        return container;
    }
}
