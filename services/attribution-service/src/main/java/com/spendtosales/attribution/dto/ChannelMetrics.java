package com.spendtosales.attribution.dto;

import java.math.BigDecimal;

// one row of the dashboard table
public record ChannelMetrics(
        String channel,
        BigDecimal spent,
        long payingCustomers,
        BigDecimal revenue,
        BigDecimal costPerCustomer,
        String verdict
) {
}