package com.spendtosales.insights.service;

import com.spendtosales.insights.entity.CustomerGroup;
import org.springframework.stereotype.Component;

// writes the text of a message
@Component
public class MessageWriter {

    // fixed texts for now, the AI will write them in the next step
    public String write(CustomerGroup group) {
        return switch (group) {
            case NEVER_BOUGHT -> "Thank you for signing up! We would love to see you soon.";
            case BOUGHT_ONCE -> "Thank you for your first order! Come and see us again.";
            case RETURNING -> "Thank you for coming back! You are one of our best customers.";
        };
    }
}