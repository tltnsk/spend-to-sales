package com.spendtosales.insights.dto;

import com.spendtosales.insights.entity.CustomerGroup;
import com.spendtosales.insights.entity.GroupMessage;

import java.time.Instant;
import java.util.UUID;

public record MessageResponse(UUID id, CustomerGroup group, String text, Instant createdAt) {

    public static MessageResponse from(GroupMessage message) {
        return new MessageResponse(message.getId(), message.getCustomerGroup(),
                message.getText(), message.getCreatedAt());
    }
}