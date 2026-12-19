package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.Channel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<Channel, UUID> {
    // "facebook" finds "Facebook"
    Optional<Channel> findByBusinessIdAndNameIgnoreCase(UUID businessId, String name);
}