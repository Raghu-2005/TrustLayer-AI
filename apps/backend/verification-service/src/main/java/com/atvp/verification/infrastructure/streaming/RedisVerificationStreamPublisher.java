package com.atvp.verification.infrastructure.streaming;

import com.atvp.verification.application.port.VerificationStreamPublisher;
import com.atvp.verification.domain.scoring.ClaimScoreResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class RedisVerificationStreamPublisher implements VerificationStreamPublisher {

    private static final Logger log = LoggerFactory.getLogger(RedisVerificationStreamPublisher.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisVerificationStreamPublisher(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishClaimResult(UUID requestId, ClaimScoreResult result) {
        publish(requestId, new StreamEvent("claim_result", result));
    }

    @Override
    public void publishCompleted(UUID requestId, double trustScore) {
        publish(requestId, new StreamEvent("completed", Map.of("trustScore", trustScore)));
    }

    @Override
    public void publishFailed(UUID requestId, String reason) {
        publish(requestId, new StreamEvent("failed", Map.of("reason", reason == null ? "unknown error" : reason)));
    }

    private void publish(UUID requestId, StreamEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            redisTemplate.convertAndSend(channelFor(requestId), json);
        } catch (Exception e) {
            log.warn("Failed to publish verification stream event for {}: {}", requestId, e.getMessage());
        }
    }

    public static String channelFor(UUID requestId) {
        return "verification:stream:" + requestId;
    }
}
