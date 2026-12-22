package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.AdSpend;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.UUID;

public interface AdSpendRepository extends JpaRepository<AdSpend, UUID> {
    // how much was spent on this channel (0 if nothing)
    @Query("select coalesce(sum(a.amount), 0) from AdSpend a where a.channelId = :channelId")
    BigDecimal sumSpent(UUID channelId);
}