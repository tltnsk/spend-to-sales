package com.spendtosales.attribution.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "sale")
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID businessId;

    private UUID uploadId;

    // null until we know who bought
    private UUID customerId;

    private LocalDate saleDate;

    private BigDecimal amount;

    private String email;

    private String phone;

    private String orderId;

    protected Sale() {}

    public Sale(UUID businessId, UUID uploadId, UUID customerId, LocalDate saleDate,
                BigDecimal amount, String email, String phone, String orderId) {
        this.businessId = businessId;
        this.uploadId = uploadId;
        this.customerId = customerId;
        this.saleDate = saleDate;
        this.amount = amount;
        this.email = email;
        this.phone = phone;
        this.orderId = orderId;
    }

    // we found out who bought
    public void linkTo(UUID customerId) {
        this.customerId = customerId;
    }

    public UUID getId() { return id; }
    public UUID getBusinessId() { return businessId; }
    public UUID getUploadId() { return uploadId; }
    public UUID getCustomerId() { return customerId; }
    public LocalDate getSaleDate() { return saleDate; }
    public BigDecimal getAmount() { return amount; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getOrderId() { return orderId; }
}