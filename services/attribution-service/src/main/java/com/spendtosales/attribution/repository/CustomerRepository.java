package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findFirstByBusinessIdAndEmail(UUID businessId, String email);

    Optional<Customer> findFirstByBusinessIdAndPhone(UUID businessId, String phone);
}