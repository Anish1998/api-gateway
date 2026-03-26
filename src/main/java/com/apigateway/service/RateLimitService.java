package com.apigateway.service;

import com.apigateway.exception.RateLimitException;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class RateLimitService {

    @Value("${app.rate-limit.capacity:100}")
    private int capacity;

    @Value("${app.rate-limit.refill-tokens:100}")
    private int refillTokens;

    @Value("${app.rate-limit.refill-duration-seconds:60}")
    private int refillDurationSeconds;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public void consume(String key) {
        Bucket bucket = buckets.computeIfAbsent(key, this::newBucket);
        if (!bucket.tryConsume(1)) {
            log.warn("Rate limit exceeded for key: {}", key);
            throw new RateLimitException("Rate limit exceeded. Please slow down your requests.");
        }
    }

    public boolean tryConsume(String key) {
        return buckets.computeIfAbsent(key, this::newBucket).tryConsume(1);
    }

    public long getAvailableTokens(String key) {
        return buckets.computeIfAbsent(key, this::newBucket).getAvailableTokens();
    }

    private Bucket newBucket(String key) {
        Bandwidth limit = Bandwidth.builder()
            .capacity(capacity)
            .refillGreedy(refillTokens, Duration.ofSeconds(refillDurationSeconds))
            .build();
        return Bucket.builder().addLimit(limit).build();
    }
}
