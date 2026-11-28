package com.deepflow.infra.notification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 사용자와 채널 단위로 SSE 연결 생명주기 관리
 *
 * 같은 사용자가 칭호, 크루 프레즌스, 댓글 알림 채널을 동시에 유지할 수 있도록 키 분리
 * 다중 인스턴스 환경에서도 이벤트를 전달할 수 있도록 Redis Pub/Sub 으로 브로드캐스트
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SseEmitterManager {

    public static final String PUBSUB_TOPIC = "deep-flow:sse:events";

    public enum Channel { ACHIEVEMENT, CREW_PRESENCE, COMMENT_NOTIFICATION }

    private record PubSubEnvelope(Long userId, Channel channel, String eventName, Object data) {}

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    private static final long SSE_TIMEOUT = 30 * 60 * 1000L;

    private String key(Long userId, Channel channel) {
        return userId + ":" + channel.name();
    }

    public SseEmitter connect(Long userId, Channel channel) {
        String compositeKey = key(userId, channel);

        // 같은 채널의 이전 연결만 닫아 다른 SSE 채널은 유지
        SseEmitter existing = emitters.remove(compositeKey);
        if (existing != null) {
            existing.complete();
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        emitter.onCompletion(() -> {
            emitters.remove(compositeKey, emitter);
            log.debug("SSE completed: key={}", compositeKey);
        });
        emitter.onTimeout(() -> {
            emitters.remove(compositeKey, emitter);
            log.debug("SSE timeout: key={}", compositeKey);
        });
        emitter.onError(e -> {
            emitters.remove(compositeKey, emitter);
            log.debug("SSE error: key={}", compositeKey);
        });

        emitters.put(compositeKey, emitter);

        try {
            emitter.send(SseEmitter.event()
                    .name("connect")
                    .data("connected"));
        } catch (IOException e) {
            emitters.remove(compositeKey, emitter);
        }

        log.info("SSE connected: key={}", compositeKey);
        return emitter;
    }

    /**
     * Redis Pub/Sub 으로 SSE 이벤트를 발행해 모든 인스턴스에 전파
     *
     * Redis 발행 실패 시 현재 인스턴스에 연결된 클라이언트라도 수신하도록 로컬 전송으로 폴백
     */
    public void send(Long userId, Channel channel, String eventName, Object data) {
        try {
            String message = objectMapper.writeValueAsString(new PubSubEnvelope(userId, channel, eventName, data));
            stringRedisTemplate.convertAndSend(PUBSUB_TOPIC, message);
        } catch (Exception e) {
            log.warn("SSE Redis 발행 실패, 로컬 전송으로 대체: userId={}, channel={}, msg={}",
                    userId, channel, e.getMessage());
            sendLocal(userId, channel, eventName, data);
        }
    }

    /**
     * Redis Pub/Sub 구독 메시지를 역직렬화해 현재 인스턴스의 SSE 연결로 전달
     */
    public void handlePubSubMessage(String rawMessage) {
        try {
            JsonNode root = objectMapper.readTree(rawMessage);
            Long userId = root.get("userId").asLong();
            Channel channel = Channel.valueOf(root.get("channel").asText());
            String eventName = root.get("eventName").asText();
            Object data = objectMapper.treeToValue(root.get("data"), Object.class);
            sendLocal(userId, channel, eventName, data);
        } catch (Exception e) {
            log.warn("SSE Pub/Sub 메시지 처리 실패: {}", e.getMessage());
        }
    }

    public void sendLocal(Long userId, Channel channel, String eventName, Object data) {
        String compositeKey = key(userId, channel);
        SseEmitter emitter = emitters.get(compositeKey);
        if (emitter == null) return;

        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(data));
        } catch (IOException e) {
            emitters.remove(compositeKey, emitter);
            log.warn("SSE send failed, removed: key={}", compositeKey);
        }
    }

    public boolean isConnected(Long userId, Channel channel) {
        return emitters.containsKey(key(userId, channel));
    }
}
