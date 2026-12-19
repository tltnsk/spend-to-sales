package com.spendtosales.attribution.entity;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "channel")
public class Channel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID businessId;

    private String name;

    protected Channel() {}

    public Channel(UUID businessId, String name) {
        this.businessId = businessId;
        this.name = name;
    }

    public UUID getId() { return id; }
    public UUID getBusinessId() { return businessId; }
    public String getName() { return name; }
}