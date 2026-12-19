package com.spendtosales.attribution.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "signup")
public class Signup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID businessId;

    private UUID uploadId;

    private UUID customerId;

    private UUID channelId;

    private LocalDate signupDate;

    protected Signup() {}

    public Signup(UUID businessId, UUID uploadId, UUID customerId, UUID channelId, LocalDate signupDate) {
        this.businessId = businessId;
        this.uploadId = uploadId;
        this.customerId = customerId;
        this.channelId = channelId;
        this.signupDate = signupDate;
    }

    public UUID getId() { return id; }
    public UUID getBusinessId() { return businessId; }
    public UUID getUploadId() { return uploadId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getChannelId() { return channelId; }
    public LocalDate getSignupDate() { return signupDate; }
}