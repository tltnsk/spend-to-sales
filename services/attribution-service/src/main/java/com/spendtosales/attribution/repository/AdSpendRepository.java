package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.AdSpend;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AdSpendRepository extends JpaRepository<AdSpend, UUID> {
}