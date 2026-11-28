package com.deepflow.infra.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * 운영 환경의 Redis 비밀번호 및 TLS 옵션을 반영한 Redisson 클라이언트 구성
 *
 * YAML 문자열 설정에서는 빈 비밀번호 조건 처리가 어려워 코드로 단일 서버 옵션 조립
 */
@Configuration
public class RedissonConfig {

    @Value("${spring.data.redis.host:localhost}")
    private String host;

    @Value("${spring.data.redis.port:6379}")
    private int port;

    @Value("${spring.data.redis.password:}")
    private String password;

    @Value("${spring.data.redis.ssl.enabled:false}")
    private boolean sslEnabled;

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient() {
        String protocol = sslEnabled ? "rediss://" : "redis://";
        Config config = new Config();
        SingleServerConfig singleServer = config.useSingleServer()
                .setAddress(protocol + host + ":" + port)
                .setConnectionMinimumIdleSize(5)
                .setConnectionPoolSize(20)
                .setTimeout(1000)
                .setRetryAttempts(1)
                .setRetryInterval(500);

        if (StringUtils.hasText(password)) {
            singleServer.setPassword(password);
        }

        return Redisson.create(config);
    }
}
