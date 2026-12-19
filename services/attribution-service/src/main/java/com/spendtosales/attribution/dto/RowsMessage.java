package com.spendtosales.attribution.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

// one message from ingestion
public record RowsMessage(
        UUID uploadId,
        UUID businessId,
        String dataType,
        int batchNumber,
        List<Map<String, String>> rows
) {
}
