package com.spendtosales.insights.dto;

import com.spendtosales.insights.entity.CustomerGroup;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// which group should we write to, and what do we offer them
public record MessageRequest(@NotNull CustomerGroup group,
                             @Size(max = 300) String offer) {
}