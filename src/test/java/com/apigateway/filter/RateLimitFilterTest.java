package com.apigateway.filter;

import com.apigateway.service.RateLimitService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RateLimitFilter")
class RateLimitFilterTest {

    @Mock RateLimitService rateLimitService;
    @Mock FilterChain filterChain;

    @InjectMocks RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(filter, "rateLimitEnabled", true);
    }

    @Test
    @DisplayName("disabled rate limiter always passes through")
    void disabled_alwaysPasses() throws Exception {
        ReflectionTestUtils.setField(filter, "rateLimitEnabled", false);

        MockHttpServletRequest req  = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilterInternal(req, res, filterChain);

        verify(filterChain).doFilter(req, res);
        verify(rateLimitService, never()).tryConsume(anyString());
    }

    @Test
    @DisplayName("allowed request passes through chain")
    void allowed_chainCalled() throws Exception {
        when(rateLimitService.getAvailableTokens(anyString())).thenReturn(99L);
        when(rateLimitService.tryConsume(anyString())).thenReturn(true);

        MockHttpServletRequest req  = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilterInternal(req, res, filterChain);

        verify(filterChain).doFilter(req, res);
        assertThat(res.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("rate-limited request returns 429 without calling chain")
    void exceeded_returns429() throws Exception {
        when(rateLimitService.getAvailableTokens(anyString())).thenReturn(0L);
        when(rateLimitService.tryConsume(anyString())).thenReturn(false);

        MockHttpServletRequest req  = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilterInternal(req, res, filterChain);

        assertThat(res.getStatus()).isEqualTo(429);
        verify(filterChain, never()).doFilter(any(), any());
    }
}
