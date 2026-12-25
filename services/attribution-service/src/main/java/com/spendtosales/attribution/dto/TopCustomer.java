package com.spendtosales.attribution.dto;


import java.math.BigDecimal;

// one row of the top customers table
public record TopCustomer(
        String name,
        String channel,
        long orders,
        BigDecimal paid
) {
}