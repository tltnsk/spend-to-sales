package com.spendtosales.insights.dto;

import com.spendtosales.insights.entity.CustomerGroup;
import jakarta.validation.constraints.NotNull;

// which group should we write to?
public record MessageRequest(@NotNull CustomerGroup group) {
}