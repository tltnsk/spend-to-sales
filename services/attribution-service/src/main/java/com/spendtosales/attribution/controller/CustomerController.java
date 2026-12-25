package com.spendtosales.attribution.controller;

import com.spendtosales.attribution.dto.CustomerSummary;
import com.spendtosales.attribution.service.CustomerService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // all customers of this business with their group
    @GetMapping
    public ResponseEntity<List<CustomerSummary>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(customerService.list(businessId(jwt)));
    }

    // get the business from the token
    private UUID businessId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("businessId"));
    }
}