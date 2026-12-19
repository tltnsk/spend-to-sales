package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SaleRepository extends JpaRepository<Sale, UUID> {
    // sales nobody was matched to yet with this email / phone
    List<Sale> findByBusinessIdAndCustomerIdIsNullAndEmail(UUID businessId, String email);

    List<Sale> findByBusinessIdAndCustomerIdIsNullAndPhone(UUID businessId, String phone);
}