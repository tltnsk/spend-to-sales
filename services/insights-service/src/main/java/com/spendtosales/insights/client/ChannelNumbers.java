package com.spendtosales.insights.client;

import java.math.BigDecimal;
import java.math.RoundingMode;

// one channel from attribution: what we spent and what its customers paid
public record ChannelNumbers(String channel, BigDecimal spent, long payingCustomers, BigDecimal revenue) {

    // what is left after paying for the ads
    public BigDecimal profit() {
        return revenue.subtract(spent);
    }

    public boolean hasAds() {
        return spent.signum() > 0;
    }

    public boolean losesMoney() {
        return profit().signum() < 0;
    }

    // spent 100 and got 250 -> 2.50 back for every euro (only for channels with ads)
    public BigDecimal backPerEuro() {
        return revenue.divide(spent, 2, RoundingMode.HALF_UP);
    }
}