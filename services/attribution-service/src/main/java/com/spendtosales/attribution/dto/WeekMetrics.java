package com.spendtosales.attribution.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

// one week for the small charts on the dashboard
public record WeekMetrics(LocalDate week, BigDecimal spent, BigDecimal revenue) {
}