package com.spendtosales.insights.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "group_message")
public class GroupMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID businessId;

    @Enumerated(EnumType.STRING)
    private CustomerGroup customerGroup;

    private String text;

    private Instant createdAt = Instant.now();

    protected GroupMessage() {}

    public GroupMessage(UUID businessId, CustomerGroup customerGroup, String text) {
        this.businessId = businessId;
        this.customerGroup = customerGroup;
        this.text = text;
    }

    public UUID getId() { return id; }
    public UUID getBusinessId() { return businessId; }
    public CustomerGroup getCustomerGroup() { return customerGroup; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}