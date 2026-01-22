package com.cloudstorage.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimiter {
    
    @Value("${app.rate-limit.capacity}")
    private long capacity;
    
    @Value("${app.rate-limit.refill-tokens}")
    private long refillTokens;
    
    @Value("${app.rate-limit.refill-duration-seconds}")
    private long refillDurationSeconds;
    
    private final Map<String, Bucket> cache = new ConcurrentHashMap<>();
    
    public Bucket resolveBucket(String key) {
        return cache.computeIfAbsent(key, k -> createNewBucket());
    }
    
    @SuppressWarnings("deprecation")
    private Bucket createNewBucket() {
        Bandwidth limit = Bandwidth.classic(capacity, 
                Refill.intervally(refillTokens, Duration.ofSeconds(refillDurationSeconds)));
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }
}
