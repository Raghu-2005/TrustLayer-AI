package com.atvp.verification.infrastructure.streaming;

/**
 * Envelope published to the Redis channel "verification:stream:{requestId}"
 * (docs/04-DATABASE-SCHEMA.md) and forwarded verbatim as an SSE event to any
 * subscribed client. type is one of "claim_result" | "completed" | "failed".
 */
public record StreamEvent(String type, Object data) {
}
