package com.spendtosales.ingestion.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

// one message to attribution: up to 500 clean rows of one upload
public record RowsMessage(
        UUID uploadId,
        UUID businessId,
        String dataType,
        int batchNumber,
        List<Map<String, String>> rows
) {
}