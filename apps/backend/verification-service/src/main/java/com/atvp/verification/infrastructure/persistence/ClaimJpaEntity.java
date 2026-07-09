package com.atvp.verification.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "claims")
public class ClaimJpaEntity {

    @Id
    private UUID id;

    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @Lob
    @Column(nullable = false)
    private String text;

    private String category;

    @Column(name = "certainty_weight", nullable = false)
    private double certaintyWeight;

    @Column(nullable = false)
    private int position;

    protected ClaimJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getRequestId() { return requestId; }
    public void setRequestId(UUID requestId) { this.requestId = requestId; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getCertaintyWeight() { return certaintyWeight; }
    public void setCertaintyWeight(double certaintyWeight) { this.certaintyWeight = certaintyWeight; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
