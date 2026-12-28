package com.spendtosales.attribution.service;

import com.spendtosales.attribution.dto.DayAmount;
import com.spendtosales.attribution.dto.WeekMetrics;
import com.spendtosales.attribution.repository.AdSpendRepository;
import com.spendtosales.attribution.repository.SaleRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

// spent and paid per week for the small charts on the dashboard
@Service
public class WeekService {

    private static final int MAX_WEEKS = 12;

    private final AdSpendRepository adSpendRepository;
    private final SaleRepository saleRepository;

    public WeekService(AdSpendRepository adSpendRepository, SaleRepository saleRepository) {
        this.adSpendRepository = adSpendRepository;
        this.saleRepository = saleRepository;
    }

    // the last 12 weeks we have data for
    public List<WeekMetrics> lastWeeks(UUID businessId) {
        Map<LocalDate, BigDecimal> spent = perWeek(adSpendRepository.sumPerDay(businessId));
        Map<LocalDate, BigDecimal> revenue = perWeek(saleRepository.sumPerDay(businessId));

        // a TreeSet is sorted, so we know the first and the last week
        TreeSet<LocalDate> weeks = new TreeSet<>(spent.keySet());
        weeks.addAll(revenue.keySet());
        if (weeks.isEmpty()) {
            return List.of();
        }

        List<WeekMetrics> result = new ArrayList<>();
        for (LocalDate week = firstWeek(weeks); !week.isAfter(weeks.last()); week = week.plusWeeks(1)) {
            result.add(new WeekMetrics(week, spent.getOrDefault(week, BigDecimal.ZERO),
                    revenue.getOrDefault(week, BigDecimal.ZERO)));
        }
        return result;
    }

    private LocalDate firstWeek(TreeSet<LocalDate> weeks) {
        LocalDate oldestAllowed = weeks.last().minusWeeks(MAX_WEEKS - 1);
        if (weeks.first().isBefore(oldestAllowed)) {
            return oldestAllowed;
        }
        return weeks.first();
    }

    // add the days of the same week together
    private Map<LocalDate, BigDecimal> perWeek(List<DayAmount> days) {
        Map<LocalDate, BigDecimal> result = new HashMap<>();
        for (DayAmount day : days) {
            result.merge(monday(day.day()), day.amount(), BigDecimal::add);
        }
        return result;
    }

    private LocalDate monday(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}