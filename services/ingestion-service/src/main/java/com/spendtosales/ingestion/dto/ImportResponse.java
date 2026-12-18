package com.spendtosales.ingestion.dto;

import java.util.UUID;

public record ImportResponse(
        UUID uploadId,
        int importedRows,
        int batches
) {
}
