package com.spendtosales.insights.controller;

import com.spendtosales.insights.dto.AdviceResponse;
import com.spendtosales.insights.service.AdviceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/insights/advice")
public class AdviceController {

    private final AdviceService adviceService;

    public AdviceController(AdviceService adviceService) {
        this.adviceService = adviceService;
    }

    // write new advice from the numbers we have now
    @PostMapping
    public ResponseEntity<AdviceResponse> create(@AuthenticationPrincipal Jwt jwt) {
        AdviceResponse response = adviceService.create(businessId(jwt), jwt.getTokenValue());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // all advice for this business
    @GetMapping
    public ResponseEntity<List<AdviceResponse>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(adviceService.list(businessId(jwt)));
    }

    // get the business from the token
    private UUID businessId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("businessId"));
    }
}