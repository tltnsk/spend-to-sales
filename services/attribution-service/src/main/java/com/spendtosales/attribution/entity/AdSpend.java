package com.spendtosales.attribution.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "ad_spend")
public class AdSpend {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID businessId;

    private UUID uploadId;

    private UUID channelId;

    private String campaign;

    private LocalDate spendDate;

    private BigDecimal amount;

    protected AdSpend() {}

    public AdSpend(UUID businessId, UUID uploadId, UUID channelId, String campaign,
                   LocalDate spendDate, BigDecimal amount) {
        this.businessId = businessId;
        this.uploadId = uploadId;
        this.channelId = channelId;
        this.campaign = campaign;
        this.spendDate = spendDate;
        this.amount = amount;
    }

    public UUID getId() { return id; }
    public UUID getBusinessId() { return businessId; }
    public UUID getUploadId() { return uploadId; }
    public UUID getChannelId() { return channelId; }
    public String getCampaign() { return campaign; }
    public LocalDate getSpendDate() { return spendDate; }
    public BigDecimal getAmount() { return amount; }
}