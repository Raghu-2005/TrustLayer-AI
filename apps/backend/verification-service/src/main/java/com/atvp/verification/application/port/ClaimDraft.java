package com.atvp.verification.application.port;

/**
 * A candidate claim as extracted by ai-service, before it's been persisted
 * with an id/position (see application.command.ExtractAndPersistClaims).
 *
 * @param certaintyWeight 1.0 normally, 2.0 if stated with high rhetorical
 *                        certainty — ai-service's extraction prompt is
 *                        responsible for setting this (see HLD.md §7).
 */
public record ClaimDraft(String text, String category, double certaintyWeight) {
}
