package com.spendtosales.insights.service;

import com.spendtosales.insights.client.GroqClient;
import com.spendtosales.insights.entity.CustomerGroup;
import org.springframework.stereotype.Component;

// tells the AI what to write
@Component
public class MessageWriter {

    private static final String RULES = """
            You write short messages from a small business to its customers.
            Write 2 or 3 friendly sentences with simple words.
            Use only the facts you get. Never invent discounts, prices, dates or names.
            Write in the language of the offer. If there is no offer, write in English.
            Return only the message, without a subject, a signature or gaps like [name].
            """;

    private final GroqClient groqClient;

    public MessageWriter(GroqClient groqClient) {
        this.groqClient = groqClient;
    }

    public String write(CustomerGroup group, String offer) {
        return groqClient.ask(RULES, describe(group) + "\n" + describeOffer(offer));
    }

    private String describe(CustomerGroup group) {
        return switch (group) {
            case NEVER_BOUGHT -> "These people signed up. Invite them to buy, but don't say that they never bought.";
            case BOUGHT_ONCE -> "These people bought once. Thank them and invite them back.";
            case RETURNING -> "These people buy often. Thank them for coming back.";
        };
    }

    private String describeOffer(String offer) {
        if (offer == null || offer.isBlank()) {
            return "There is no special offer.";
        }
        return "The offer: " + offer;
    }
}