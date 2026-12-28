package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import com.spendtosales.attribution.dto.TopCustomer;
import com.spendtosales.attribution.dto.DayAmount;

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

    // the 10 customers who paid the most
    @Query("""
            select new com.spendtosales.attribution.dto.TopCustomer(
                coalesce(c.name, c.email, c.phone),
                ch.name,
                count(case when s.amount > 0 then 1 end),
                sum(s.amount))
            from Sale s
            join Customer c on s.customerId = c.id
            left join Channel ch on c.firstChannelId = ch.id
            where c.businessId = :businessId
            group by c.id, c.name, c.email, c.phone, ch.name
            order by sum(s.amount) desc, c.name
            limit 10
            """)
    List<TopCustomer> findTopCustomers(UUID businessId);

    // how much the customers who came from a channel paid on each day
    @Query("""
            select new com.spendtosales.attribution.dto.DayAmount(s.saleDate, sum(s.amount))
            from Sale s
            join Customer c on s.customerId = c.id
            where c.businessId = :businessId and c.firstChannelId is not null
            group by s.saleDate
            """)
    List<DayAmount> sumPerDay(UUID businessId);
}