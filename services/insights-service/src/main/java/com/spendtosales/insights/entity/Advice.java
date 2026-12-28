package com.spendtosales.insights.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "advice")
public class Advice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID businessId;

    private String text;

    private Instant createdAt = Instant.now();

    protected Advice() {}

    public Advice(UUID businessId, String text) {
        this.businessId = businessId;
        this.text = text;
    }

    public UUID getId() { return id; }
    public UUID getBusinessId() { return businessId; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}