package com.spendtosales.attribution.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

// all money of one day added together
public record DayAmount(LocalDate day, BigDecimal amount) {
}