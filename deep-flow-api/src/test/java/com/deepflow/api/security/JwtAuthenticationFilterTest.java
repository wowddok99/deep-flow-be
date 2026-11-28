package com.deepflow.api.security;

import com.deepflow.application.port.out.auth.TokenProvider;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sse_스트림_경로에서는_쿼리_파라미터_토큰을_허용한다() throws Exception {
        TokenProvider tokenProvider = mock(TokenProvider.class);
        when(tokenProvider.parseAndValidate("valid-token"))
                .thenReturn(Optional.of(new TokenProvider.TokenClaims("tester", 1L, "USER", TokenProvider.TOKEN_TYPE_ACCESS)));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(tokenProvider);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/notifications/comments/stream");
        request.setParameter("token", "valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void 일반_API_경로에서는_쿼리_파라미터_토큰을_무시한다() throws Exception {
        TokenProvider tokenProvider = mock(TokenProvider.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(tokenProvider);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/sessions");
        request.setParameter("token", "valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(tokenProvider);
        verify(chain).doFilter(request, response);
    }

    @Test
    void Authorization_Bearer_헤더는_일반_API_경로에서_정상_인증된다() throws Exception {
        TokenProvider tokenProvider = mock(TokenProvider.class);
        when(tokenProvider.parseAndValidate("bearer-token"))
                .thenReturn(Optional.of(new TokenProvider.TokenClaims("tester2", 2L, "USER", TokenProvider.TOKEN_TYPE_ACCESS)));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(tokenProvider);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/sessions");
        request.addHeader("Authorization", "Bearer bearer-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        verify(chain).doFilter(request, response);
    }
}
