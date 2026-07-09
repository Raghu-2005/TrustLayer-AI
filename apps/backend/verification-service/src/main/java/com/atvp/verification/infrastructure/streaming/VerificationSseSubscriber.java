package com.atvp.verification.infrastructure.streaming;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Bridges a Redis pub/sub channel to an SSE connection for exactly one
 * verification request. Using Redis (rather than an in-process event bus)
 * means this works correctly even when the HTTP request handling the SSE
 * connection lands on a different verification-service replica than the
 * one running the pipeline (docs/04-DATABASE-SCHEMA.md Redis key
 * namespaces already documents this channel).
 */
@Component
public class VerificationSseSubscriber {

    private static final Logger log = LoggerFactory.getLogger(VerificationSseSubscriber.class);
    private static final long EMITTER_TIMEOUT_MS = TimeUnit.MINUTES.toMillis(5);

    private final RedisMessageListenerContainer listenerContainer;

    public VerificationSseSubscriber(RedisMessageListenerContainer listenerContainer) {
        this.listenerContainer = listenerContainer;
    }

    public SseEmitter subscribe(UUID requestId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        ChannelTopic topic = new ChannelTopic(RedisVerificationStreamPublisher.channelFor(requestId));

        MessageListener listener = (Message message, byte[] pattern) -> {
            try {
                String payload = new String(message.getBody(), StandardCharsets.UTF_8);
                emitter.send(SseEmitter.event().data(payload));
            } catch (Exception e) {
                log.debug("SSE emitter closed while sending for request {}: {}", requestId, e.getMessage());
            }
        };

        listenerContainer.addMessageListener(listener, topic);

        Runnable cleanup = () -> listenerContainer.removeMessageListener(listener, topic);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        return emitter;
    }
}
