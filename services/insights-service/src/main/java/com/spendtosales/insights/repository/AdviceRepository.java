package com.spendtosales.insights.repository;

import com.spendtosales.insights.entity.Advice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AdviceRepository extends JpaRepository<Advice, UUID> {
    // all advices
    List<Advice> findByBusinessIdOrderByCreatedAtDesc(UUID businessId);
}