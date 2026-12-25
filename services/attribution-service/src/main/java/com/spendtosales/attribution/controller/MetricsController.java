package com.spendtosales.attribution.controller;

import com.spendtosales.attribution.dto.ChannelMetrics;
import com.spendtosales.attribution.service.MetricsService;
import com.spendtosales.attribution.dto.TopCustomer;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/metrics")
public class MetricsController {

    private final MetricsService metricsService;

    public MetricsController(MetricsService metricsService) {
        this.metricsService = metricsService;
    }

    // the dashboard table (spent, paying customers, revenue and verdict per channel)
    @GetMapping("/channels")
    public ResponseEntity<List<ChannelMetrics>> channels(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(metricsService.channelMetrics(businessId(jwt)));
    }

    // the customers who paid the most
    @GetMapping("/customers")
    public ResponseEntity<List<TopCustomer>> customers(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(metricsService.topCustomers(businessId(jwt)));
    }

    // get the business from the token
    private UUID businessId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("businessId"));
    }
}