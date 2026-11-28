package com.deepflow.infra.search;

import com.deepflow.application.port.out.search.SessionIndexer;
import com.deepflow.application.session.dto.SessionSharedPayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * MySQL Fulltext 검색 모드에서 외부 색인을 생략하는 기본 구현체
 *
 * 아웃박스 워커가 Elasticsearch 없이도 정상 동작하도록 빈 의존성 충족
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.search.engine", havingValue = "mysql", matchIfMissing = true)
public class NoOpSessionIndexer implements SessionIndexer {

    @Override
    public void index(SessionSharedPayload payload) {
        log.debug("MySQL 검색 모드이므로 외부 색인 생략: sessionId={}", payload.sessionId());
    }

    @Override
    public void delete(Long sessionId) {
        log.debug("MySQL 검색 모드이므로 외부 색인 삭제 생략: sessionId={}", sessionId);
    }
}
