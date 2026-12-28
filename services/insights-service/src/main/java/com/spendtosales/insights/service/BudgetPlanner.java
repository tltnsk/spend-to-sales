package com.spendtosales.insights.service;

import com.spendtosales.insights.client.ChannelNumbers;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

// does the math and decides what to suggest
@Component
public class BudgetPlanner {

    // we move only 20%, so a wrong guess doesn't cost much
    private static final BigDecimal PART_TO_MOVE = new BigDecimal("0.20");

    // with fewer customers the result can be just luck
    private static final int ENOUGH_CUSTOMERS = 20;

    // everything the AI needs to know
    public String facts(List<ChannelNumbers> channels) {
        List<String> facts = new ArrayList<>();
        for (ChannelNumbers channel : channels) {
            facts.add(describe(channel));
        }
        facts.add(mostMoney(channels));
        facts.add("Suggestion: " + suggestion(channels));
        if (countCustomers(channels) < ENOUGH_CUSTOMERS) {
            facts.add("Warning: there are only a few paying customers so far, so this is a first hint and not a proof.");
        }
        return String.join("\n", facts);
    }

    private String describe(ChannelNumbers channel) {
        String result = channel.channel() + ": " + channel.payingCustomers() + " paying customers, they paid "
                + euro(channel.revenue());
        if (!channel.hasAds()) {
            return result + ", no money spent on ads.";
        }
        return result + ", spent on ads " + euro(channel.spent()) + ", every 1 euro brought back "
                + euro(channel.backPerEuro()) + ".";
    }

    // the same rule as "Best channel" on the dashboard
    private String mostMoney(List<ChannelNumbers> channels) {
        ChannelNumbers best = channels.stream().max(Comparator.comparing(ChannelNumbers::profit)).orElseThrow();
        if (best.profit().signum() <= 0) {
            return "No channel makes money yet.";
        }
        return best.channel() + " makes the most money: " + euro(best.profit()) + " after paying for the ads.";
    }

    private String suggestion(List<ChannelNumbers> channels) {
        List<ChannelNumbers> withAds = channels.stream().filter(ChannelNumbers::hasAds).toList();
        if (withAds.isEmpty()) {
            return "upload the ad spend first, then we can compare the channels.";
        }
        // take from the channel that loses the most, give to the one that brings back the most per euro
        ChannelNumbers worst = Collections.min(withAds, Comparator.comparing(ChannelNumbers::profit));
        ChannelNumbers best = Collections.max(withAds, Comparator.comparing(ChannelNumbers::backPerEuro));
        if (best.losesMoney()) {
            return "no ads earn their money back, so don't spend more on them yet.";
        }
        if (worst.losesMoney()) {
            return move(worst, best);
        }
        return "all ads earn their money back. If there is extra money, put it in " + best.channel() + " first.";
    }

    private String move(ChannelNumbers from, ChannelNumbers to) {
        BigDecimal amount = from.spent().multiply(PART_TO_MOVE);
        return "move 20% of the " + from.channel() + " money (" + euro(amount) + ") to " + to.channel()
                + " as a test, then compare again.";
    }

    private long countCustomers(List<ChannelNumbers> channels) {
        return channels.stream().mapToLong(ChannelNumbers::payingCustomers).sum();
    }

    // 400 -> "€400.00"
    private String euro(BigDecimal amount) {
        return "€" + amount.setScale(2, RoundingMode.HALF_UP);
    }
}