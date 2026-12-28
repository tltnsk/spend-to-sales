package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.AdSpend;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import com.spendtosales.attribution.dto.DayAmount;
import java.util.List;

import java.math.BigDecimal;
import java.util.UUID;

public interface AdSpendRepository extends JpaRepository<AdSpend, UUID> {
    // how much was spent on this channel (0 if nothing)
    @Query("select coalesce(sum(a.amount), 0) from AdSpend a where a.channelId = :channelId")
    BigDecimal sumSpent(UUID channelId);
    // how much was spent on each day
    @Query("""
            select new com.spendtosales.attribution.dto.DayAmount(a.spendDate, sum(a.amount))
            from AdSpend a
            where a.businessId = :businessId
            group by a.spendDate
            """)
    List<DayAmount> sumPerDay(UUID businessId);
}