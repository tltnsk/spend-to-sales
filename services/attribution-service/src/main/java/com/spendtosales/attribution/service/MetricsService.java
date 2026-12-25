package com.spendtosales.attribution.service;

import com.spendtosales.attribution.dto.ChannelMetrics;
import com.spendtosales.attribution.entity.Channel;
import com.spendtosales.attribution.repository.AdSpendRepository;
import com.spendtosales.attribution.repository.ChannelRepository;
import com.spendtosales.attribution.repository.SaleRepository;
import org.springframework.stereotype.Service;
import com.spendtosales.attribution.dto.TopCustomer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class MetricsService {

    private final ChannelRepository channelRepository;
    private final AdSpendRepository adSpendRepository;
    private final SaleRepository saleRepository;

    public MetricsService(ChannelRepository channelRepository, AdSpendRepository adSpendRepository,
                          SaleRepository saleRepository) {
        this.channelRepository = channelRepository;
        this.adSpendRepository = adSpendRepository;
        this.saleRepository = saleRepository;
    }

    // one row per channel of this business
    public List<ChannelMetrics> channelMetrics(UUID businessId) {
        List<ChannelMetrics> result = new ArrayList<>();
        for (Channel channel : channelRepository.findByBusinessIdOrderByNameAsc(businessId)) {
            result.add(metricsFor(channel));
        }
        return result;
    }

    // the customers who paid the most
    public List<TopCustomer> topCustomers(UUID businessId) {
        return saleRepository.findTopCustomers(businessId);
    }

    private ChannelMetrics metricsFor(Channel channel) {
        BigDecimal spent = adSpendRepository.sumSpent(channel.getId());
        long payingCustomers = saleRepository.countPayingCustomers(channel.getId());
        BigDecimal revenue = saleRepository.sumRevenue(channel.getId());
        return new ChannelMetrics(channel.getName(), spent, payingCustomers, revenue,
                costPerCustomer(spent, payingCustomers), verdict(spent, payingCustomers, revenue));
    }

    // null if nobody paid, because we can't divide by 0
    private BigDecimal costPerCustomer(BigDecimal spent, long payingCustomers) {
        if (payingCustomers == 0) {
            return null;
        }
        return spent.divide(BigDecimal.valueOf(payingCustomers), 2, RoundingMode.HALF_UP);
    }

    // worth it if the customers paid back at least what we spent
    private String verdict(BigDecimal spent, long payingCustomers, BigDecimal revenue) {
        if (payingCustomers == 0) {
            return "no paying customers";
        }
        if (revenue.compareTo(spent) >= 0) {
            return "worth it";
        }
        return "losing money";
    }
}