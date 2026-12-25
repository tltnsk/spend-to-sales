package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import com.spendtosales.attribution.dto.CustomerSummary;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findFirstByBusinessIdAndEmail(UUID businessId, String email);

    Optional<Customer> findFirstByBusinessIdAndPhone(UUID businessId, String phone);

    // every customer with their orders, newest sign-up first
    // left join keeps the customers without any sales
    @Query("""
            select new com.spendtosales.attribution.dto.CustomerSummary(
                c.id, c.name, c.email, c.phone,
                ch.name,
                c.firstSeen,
                max(case when s.amount > 0 then s.saleDate end),
                count(case when s.amount > 0 then 1 end),
                sum(s.amount))
            from Customer c
            left join Channel ch on c.firstChannelId = ch.id
            left join Sale s on s.customerId = c.id
            where c.businessId = :businessId
            group by c.id, c.name, c.email, c.phone, ch.name, c.firstSeen
            order by c.firstSeen desc, c.name
            """)
    List<CustomerSummary> findSummaries(UUID businessId);
}