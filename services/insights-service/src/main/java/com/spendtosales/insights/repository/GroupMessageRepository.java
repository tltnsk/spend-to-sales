package com.spendtosales.insights.repository;

import com.spendtosales.insights.entity.GroupMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GroupMessageRepository extends JpaRepository<GroupMessage, UUID> {
    // all messages of one business, newest first
    List<GroupMessage> findByBusinessIdOrderByCreatedAtDesc(UUID businessId);
}