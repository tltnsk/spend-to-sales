package com.spendtosales.attribution.service;

import com.spendtosales.attribution.dto.RowsMessage;
import com.spendtosales.attribution.entity.AdSpend;
import com.spendtosales.attribution.entity.Channel;
import com.spendtosales.attribution.entity.Customer;
import com.spendtosales.attribution.entity.ProcessedBatch;
import com.spendtosales.attribution.entity.Sale;
import com.spendtosales.attribution.entity.Signup;
import com.spendtosales.attribution.repository.AdSpendRepository;
import com.spendtosales.attribution.repository.ChannelRepository;
import com.spendtosales.attribution.repository.CustomerRepository;
import com.spendtosales.attribution.repository.ProcessedBatchRepository;
import com.spendtosales.attribution.repository.SaleRepository;
import com.spendtosales.attribution.repository.SignupRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class RowsService {

    private static final Logger log = LoggerFactory.getLogger(RowsService.class);

    private final ProcessedBatchRepository processedBatchRepository;
    private final ChannelRepository channelRepository;
    private final AdSpendRepository adSpendRepository;
    private final CustomerRepository customerRepository;
    private final SignupRepository signupRepository;
    private final SaleRepository saleRepository;

    public RowsService(ProcessedBatchRepository processedBatchRepository, ChannelRepository channelRepository,
                       AdSpendRepository adSpendRepository, CustomerRepository customerRepository,
                       SignupRepository signupRepository, SaleRepository saleRepository) {
        this.processedBatchRepository = processedBatchRepository;
        this.channelRepository = channelRepository;
        this.adSpendRepository = adSpendRepository;
        this.customerRepository = customerRepository;
        this.signupRepository = signupRepository;
        this.saleRepository = saleRepository;
    }

    // saves one message from ingestion
    @Transactional
    public void saveBatch(RowsMessage message) {
        if (alreadySaved(message)) {
            log.info("Skipping batch {} of upload {}: already saved", message.batchNumber(), message.uploadId());
            return;
        }

        if (message.dataType().equals("AD_SPEND")) {
            saveAdSpends(message);
        } else if (message.dataType().equals("SIGNUPS")) {
            saveSignups(message);
        } else if (message.dataType().equals("SALES")) {
            saveSales(message);
        } else {
            log.warn("Skipping batch {} of upload {}: unknown data type {}",
                    message.batchNumber(), message.uploadId(), message.dataType());
            return;
        }

        // remember this message, so we skip it if it arrives again
        processedBatchRepository.save(new ProcessedBatch(message.uploadId(), message.batchNumber()));
    }

    private boolean alreadySaved(RowsMessage message) {
        return processedBatchRepository.existsByUploadIdAndBatchNumber(message.uploadId(), message.batchNumber());
    }

    private void saveAdSpends(RowsMessage message) {
        for (Map<String, String> row : message.rows()) {
            UUID channelId = findOrCreateChannel(message.businessId(), row.get("channel"));
            adSpendRepository.save(new AdSpend(message.businessId(), message.uploadId(), channelId,
                    emptyToNull(row.get("campaign")), date(row), amount(row)));
        }
    }

    private void saveSignups(RowsMessage message) {
        for (Map<String, String> row : message.rows()) {
            saveSignup(message, row);
        }
    }

    // find or create the customer, then keep the sign-up as history
    private void saveSignup(RowsMessage message, Map<String, String> row) {
        UUID businessId = message.businessId();
        LocalDate date = date(row);
        UUID channelId = findOrCreateChannel(businessId, row.get("source"));

        Customer customer = findCustomer(businessId, row);
        if (customer == null) {
            customer = createCustomer(businessId, row, date, channelId);
        } else if (date.isBefore(customer.getFirstSeen())) {
            // this sign-up is earlier than the one we have, so this channel gets the credit instead
            customer.changeFirstTouch(date, channelId);
            customerRepository.save(customer);
        }

        signupRepository.save(new Signup(businessId, message.uploadId(), customer.getId(), channelId, date));
    }

    private Customer createCustomer(UUID businessId, Map<String, String> row, LocalDate date, UUID channelId) {
        Customer customer = customerRepository.save(new Customer(businessId, email(row), phone(row),
                emptyToNull(row.get("name")), date, channelId));
        linkEarlierSales(customer);
        return customer;
    }

    // sales that arrived before the sign-up get linked now
    private void linkEarlierSales(Customer customer) {
        List<Sale> sales = new ArrayList<>();
        if (customer.getEmail() != null) {
            sales.addAll(saleRepository.findByBusinessIdAndCustomerIdIsNullAndEmail(
                    customer.getBusinessId(), customer.getEmail()));
        }
        if (customer.getPhone() != null) {
            sales.addAll(saleRepository.findByBusinessIdAndCustomerIdIsNullAndPhone(
                    customer.getBusinessId(), customer.getPhone()));
        }
        for (Sale sale : sales) {
            sale.linkTo(customer.getId());
        }
        saleRepository.saveAll(sales);
    }

    private void saveSales(RowsMessage message) {
        for (Map<String, String> row : message.rows()) {
            UUID customerId = null;
            Customer customer = findCustomer(message.businessId(), row);
            if (customer != null) {
                customerId = customer.getId();
            }
            saleRepository.save(new Sale(message.businessId(), message.uploadId(), customerId, date(row),
                    amount(row), email(row), phone(row), emptyToNull(row.get("orderId"))));
        }
    }

    // by email first, then by phone
    // null if we don't know this person yet
    private Customer findCustomer(UUID businessId, Map<String, String> row) {
        String email = email(row);
        if (email != null) {
            Optional<Customer> byEmail = customerRepository.findFirstByBusinessIdAndEmail(businessId, email);
            if (byEmail.isPresent()) {
                return byEmail.get();
            }
        }
        String phone = phone(row);
        if (phone != null) {
            Optional<Customer> byPhone = customerRepository.findFirstByBusinessIdAndPhone(businessId, phone);
            if (byPhone.isPresent()) {
                return byPhone.get();
            }
        }
        return null;
    }

    // null if the row has no channel (a sign-up without a source)
    private UUID findOrCreateChannel(UUID businessId, String name) {
        if (emptyToNull(name) == null) {
            return null;
        }
        Optional<Channel> existing = channelRepository.findByBusinessIdAndNameIgnoreCase(businessId, name.trim());
        if (existing.isPresent()) {
            return existing.get().getId();
        }
        return channelRepository.save(new Channel(businessId, name.trim())).getId();
    }

    // ingestion already cleaned the values
    private LocalDate date(Map<String, String> row) {
        return LocalDate.parse(row.get("date"));
    }

    private BigDecimal amount(Map<String, String> row) {
        return new BigDecimal(row.get("amount"));
    }

    private String email(Map<String, String> row) {
        return emptyToNull(row.get("email"));
    }

    private String phone(Map<String, String> row) {
        return emptyToNull(row.get("phone"));
    }

    // ingestion sends "" for an empty cell
    // we store null instead
    private String emptyToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
