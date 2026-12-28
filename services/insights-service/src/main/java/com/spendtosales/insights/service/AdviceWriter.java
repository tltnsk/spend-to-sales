package com.spendtosales.insights.service;

import com.spendtosales.insights.client.ChannelNumbers;
import com.spendtosales.insights.client.GroqClient;
import org.springframework.stereotype.Component;

import java.util.List;

// asks the AI to explain the numbers in simple words
@Component
public class AdviceWriter {

    private static final String RULES = """
            You explain ad results to the owner of a small business.
            Write 3 or 4 short sentences with simple words, each one on a new line.
            Say which channel makes the most money, which one loses money (if any) and what to do next.
            If there is a warning, end with it.
            Use only the facts you get. Never calculate or invent numbers, reasons or dates.
            The suggestion is already decided, don't change it.
            Return only plain text, without a title, a list or symbols like * and #.
            """;

    private final BudgetPlanner budgetPlanner;
    private final GroqClient groqClient;

    public AdviceWriter(BudgetPlanner budgetPlanner, GroqClient groqClient) {
        this.budgetPlanner = budgetPlanner;
        this.groqClient = groqClient;
    }

    public String write(List<ChannelNumbers> channels) {
        return groqClient.ask(RULES, budgetPlanner.facts(channels));
    }
}