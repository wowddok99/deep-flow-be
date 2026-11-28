package com.deepflow.infra.search;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;

/**
 * Elasticsearch 검색 엔진 선택 시에만 ES 리포지토리 활성화
 *
 * MySQL Fulltext 모드에서 불필요한 ES 인덱스 초기화와 연결 실패 방지
 */
@Configuration
@ConditionalOnProperty(name = "app.search.engine", havingValue = "es")
@EnableElasticsearchRepositories(basePackages = "com.deepflow.infra.search")
public class ElasticsearchSearchConfig {
}
