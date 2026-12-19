package com.spendtosales.attribution.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

// a message we already saved, so we can skip it if it arrives again
@Entity
@Table(name = "processed_batch")
public class ProcessedBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID uploadId;

    private int batchNumber;

    private Instant processedAt = Instant.now();

    protected ProcessedBatch() {}

    public ProcessedBatch(UUID uploadId, int batchNumber) {
        this.uploadId = uploadId;
        this.batchNumber = batchNumber;
    }

    public UUID getId() { return id; }
    public UUID getUploadId() { return uploadId; }
    public int getBatchNumber() { return batchNumber; }
    public Instant getProcessedAt() { return processedAt; }
}