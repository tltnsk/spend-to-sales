package com.spendtosales.insights.dto;

import com.spendtosales.insights.entity.Advice;

import java.time.Instant;
import java.util.UUID;

public record AdviceResponse(UUID id, String text, Instant createdAt) {

    public static AdviceResponse from(Advice advice) {
        return new AdviceResponse(advice.getId(), advice.getText(), advice.getCreatedAt());
    }
}