package com.deepflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.elasticsearch.ElasticsearchRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Elasticsearch 리포지토리는 app.search.engine=es 일 때만 조건부로 활성화
@SpringBootApplication(exclude = {
        UserDetailsServiceAutoConfiguration.class,
        ElasticsearchRepositoriesAutoConfiguration.class
})
@EnableScheduling
public class DeepFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(DeepFlowApplication.class, args);
    }
}
