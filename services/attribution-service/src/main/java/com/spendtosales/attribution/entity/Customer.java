package com.spendtosales.attribution.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "customer")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID businessId;

    private String email;

    private String phone;

    private String name;

    private LocalDate firstSeen;

    // the channel of the earliest sign-up gets the credit
    private UUID firstChannelId;

    protected Customer() {}

    public Customer(UUID businessId, String email, String phone, String name,
                    LocalDate firstSeen, UUID firstChannelId) {
        this.businessId = businessId;
        this.email = email;
        this.phone = phone;
        this.name = name;
        this.firstSeen = firstSeen;
        this.firstChannelId = firstChannelId;
    }

    // an earlier sign-up was found, so that channel gets the credit
    public void changeFirstTouch(LocalDate date, UUID channelId) {
        this.firstSeen = date;
        this.firstChannelId = channelId;
    }

    public UUID getId() { return id; }
    public UUID getBusinessId() { return businessId; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getName() { return name; }
    public LocalDate getFirstSeen() { return firstSeen; }
    public UUID getFirstChannelId() { return firstChannelId; }
}