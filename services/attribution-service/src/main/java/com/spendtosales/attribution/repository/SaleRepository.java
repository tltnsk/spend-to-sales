package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface SaleRepository extends JpaRepository<Sale, UUID> {
    // sales nobody was matched to yet with this email or phone
    List<Sale> findByBusinessIdAndCustomerIdIsNullAndEmail(UUID businessId, String email);

    List<Sale> findByBusinessIdAndCustomerIdIsNullAndPhone(UUID businessId, String phone);

    // how many customers who came from this channel bought something
    @Query("select count(distinct s.customerId) from Sale s join Customer c on s.customerId = c.id "
            + "where c.firstChannelId = :channelId")
    long countPayingCustomers(UUID channelId);

    // how much the customers who came from this channel paid
    @Query("select coalesce(sum(s.amount), 0) from Sale s join Customer c on s.customerId = c.id "
            + "where c.firstChannelId = :channelId")
    BigDecimal sumRevenue(UUID channelId);
}