package com.deepflow.infra.notification;

import com.deepflow.application.crew.dto.CrewPresencePayload;
import com.deepflow.application.port.out.notification.CrewPresenceNotifier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class SseCrewPresenceNotifier implements CrewPresenceNotifier {

    private final SseEmitterManager sseEmitterManager;

    @Override
    public void broadcastToUsers(List<Long> userIds, CrewPresencePayload payload) {
        if (userIds == null || userIds.isEmpty()) return;
        for (Long userId : userIds) {
            // 수신자가 다른 인스턴스에 연결돼 있을 수 있으므로 로컬 연결 여부와 무관하게 발행
            sseEmitterManager.send(userId, SseEmitterManager.Channel.CREW_PRESENCE, "crew-presence", payload);
        }
    }
}
