package com.spendtosales.insights.client;

import java.util.List;

// what we send to Groq
public record GroqRequest(String model, List<GroqMessage> messages) {
}