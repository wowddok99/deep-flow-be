package com.deepflow.api.interceptor;

import com.deepflow.application.port.out.ratelimit.RateLimiter;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitInterceptorTest {

    @Test
    void X_Forwarded_For_위조_헤더를_무시하고_remoteAddr_기준으로_한도를_적용한다() throws Exception {
        RateLimiter rateLimiter = mock(RateLimiter.class);
        Bucket bucket = mock(Bucket.class);
        ConsumptionProbe probe = mock(ConsumptionProbe.class);

        when(rateLimiter.isInPenaltyBox("10.0.0.5")).thenReturn(false);
        when(rateLimiter.resolveBucket(eq("rate_limit:ip:10.0.0.5"), anyBoolean())).thenReturn(bucket);
        when(bucket.tryConsumeAndReturnRemaining(anyLong())).thenReturn(probe);
        when(probe.isConsumed()).thenReturn(true);
        when(probe.getRemainingTokens()).thenReturn(99L);

        RateLimitInterceptor interceptor = new RateLimitInterceptor(rateLimiter);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/sessions");
        request.setRemoteAddr("10.0.0.5");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isTrue();
        verify(rateLimiter).resolveBucket("rate_limit:ip:10.0.0.5", false);
    }
}
