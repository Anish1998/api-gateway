package com.apigateway.service;

import com.apigateway.exception.RateLimitException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("RateLimitService")
class RateLimitServiceTest {

    private RateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        rateLimitService = new RateLimitService();
        ReflectionTestUtils.setField(rateLimitService, "capacity", 5);
        ReflectionTestUtils.setField(rateLimitService, "refillTokens", 5);
        ReflectionTestUtils.setField(rateLimitService, "refillDurationSeconds", 60);
    }

    @Test
    @DisplayName("tryConsume returns true when tokens available")
    void tryConsume_tokenAvailable_returnsTrue() {
        assertThat(rateLimitService.tryConsume("user:alice")).isTrue();
    }

    @Test
    @DisplayName("consume succeeds within capacity")
    void consume_withinCapacity_doesNotThrow() {
        for (int i = 0; i < 5; i++) {
            rateLimitService.consume("user:alice");
        }
    }

    @Test
    @DisplayName("consume throws RateLimitException when bucket exhausted")
    void consume_exhausted_throwsException() {
        for (int i = 0; i < 5; i++) {
            rateLimitService.tryConsume("user:bob");
        }
        assertThatThrownBy(() -> rateLimitService.consume("user:bob"))
            .isInstanceOf(RateLimitException.class);
    }

    @Test
    @DisplayName("tryConsume returns false when bucket exhausted")
    void tryConsume_exhausted_returnsFalse() {
        for (int i = 0; i < 5; i++) {
            rateLimitService.tryConsume("user:charlie");
        }
        assertThat(rateLimitService.tryConsume("user:charlie")).isFalse();
    }

    @Test
    @DisplayName("getAvailableTokens returns remaining token count")
    void getAvailableTokens_returnsCount() {
        assertThat(rateLimitService.getAvailableTokens("user:dave")).isEqualTo(5);
        rateLimitService.tryConsume("user:dave");
        assertThat(rateLimitService.getAvailableTokens("user:dave")).isEqualTo(4);
    }

    @Test
    @DisplayName("separate keys have independent buckets")
    void separateKeys_independentBuckets() {
        for (int i = 0; i < 5; i++) {
            rateLimitService.tryConsume("user:alice");
        }
        // user:bob should still have tokens
        assertThat(rateLimitService.tryConsume("user:bob")).isTrue();
    }
}
