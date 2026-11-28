package com.deepflow.infra.notification;

import com.deepflow.application.port.out.notification.CommentNotificationNotifier;
import com.deepflow.application.session.dto.CommentNotificationPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SseCommentNotificationNotifier implements CommentNotificationNotifier {

    private final SseEmitterManager sseEmitterManager;

    @Override
    public void notifyTo(Long userId, CommentNotificationPayload payload) {
        // 수신자가 다른 인스턴스에 연결돼 있을 수 있으므로 로컬 연결 여부와 무관하게 발행
        sseEmitterManager.send(userId, SseEmitterManager.Channel.COMMENT_NOTIFICATION, "comment-notification", payload);
    }
}
