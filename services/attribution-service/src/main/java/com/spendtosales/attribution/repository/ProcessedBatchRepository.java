package com.spendtosales.attribution.repository;

import com.spendtosales.attribution.entity.ProcessedBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedBatchRepository extends JpaRepository<ProcessedBatch, UUID> {
    boolean existsByUploadIdAndBatchNumber(UUID uploadId, int batchNumber);
}