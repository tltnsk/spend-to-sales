package com.spendtosales.ingestion.service;

import com.spendtosales.ingestion.config.RabbitConfig;
import com.spendtosales.ingestion.dto.ImportResponse;
import com.spendtosales.ingestion.dto.RowsMessage;
import com.spendtosales.ingestion.entity.StagedRow;
import com.spendtosales.ingestion.entity.Upload;
import com.spendtosales.ingestion.repository.StagedRowRepository;
import com.spendtosales.ingestion.repository.UploadRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ImportService {

    // rows per message, so one big file doesn't become one huge message
    private static final int BATCH_SIZE = 500;

    private final UploadService uploadService;
    private final UploadRepository uploadRepository;
    private final StagedRowRepository stagedRowRepository;
    private final RabbitTemplate rabbitTemplate;

    public ImportService(UploadService uploadService, UploadRepository uploadRepository,
                         StagedRowRepository stagedRowRepository, RabbitTemplate rabbitTemplate) {
        this.uploadService = uploadService;
        this.uploadRepository = uploadRepository;
        this.stagedRowRepository = stagedRowRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    // sends the valid rows to attribution and marks the upload as imported
    @Transactional
    public ImportResponse importRows(UUID uploadId, UUID businessId) {
        Upload upload = uploadService.findForBusiness(uploadId, businessId);
        checkCanImport(upload);

        List<StagedRow> validRows = stagedRowRepository.findByUploadIdAndStatusOrderByRowNumber(uploadId, "VALID");
        if (validRows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "There are no valid rows to import");
        }

        int batches = sendInBatches(upload, validRows);

        upload.markImported();
        uploadRepository.save(upload);

        return new ImportResponse(uploadId, validRows.size(), batches);
    }

    private void checkCanImport(Upload upload) {
        if (upload.getStatus().equals("IMPORTED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This upload was already imported");
        }
        if (!upload.getStatus().equals("MAPPED")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Map the columns before importing");
        }
    }

    // one message per 500 rows; returns how many messages were sent
    private int sendInBatches(Upload upload, List<StagedRow> validRows) {
        int batchNumber = 0;
        for (int start = 0; start < validRows.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, validRows.size());

            List<Map<String, String>> rows = new ArrayList<>();
            for (StagedRow row : validRows.subList(start, end)) {
                rows.add(row.getNormalized());
            }

            batchNumber++;
            rabbitTemplate.convertAndSend(RabbitConfig.ROWS_QUEUE, new RowsMessage(
                    upload.getId(), upload.getBusinessId(), upload.getDataType(), batchNumber, rows));
        }
        return batchNumber;
    }
}