package com.spendtosales.attribution.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

// one row of the customers page
public record CustomerSummary(
        UUID id,
        String name,
        String email,
        String phone,
        String channel,
        LocalDate signedUp,
        LocalDate lastOrder,
        long orders,
        BigDecimal paid
) {
    // someone who never bought has no sales to add up, so we show 0
    public CustomerSummary {
        if (paid == null) {
            paid = BigDecimal.ZERO;
        }
    }
    // the group depends on how many times they bought
    @JsonProperty
    public String group() {
        if (orders == 0) {
            return "NEVER_BOUGHT";
        }
        if (orders == 1) {
            return "BOUGHT_ONCE";
        }
        return "RETURNING";
    }
}