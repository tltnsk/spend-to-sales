package com.spendtosales.attribution.service;

import com.spendtosales.attribution.dto.CustomerSummary;
import com.spendtosales.attribution.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // everyone who signed up, also the ones who never bought
    public List<CustomerSummary> list(UUID businessId) {
        return customerRepository.findSummaries(businessId);
    }
}