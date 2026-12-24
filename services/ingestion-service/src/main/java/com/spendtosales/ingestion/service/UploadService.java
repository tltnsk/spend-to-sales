package com.spendtosales.ingestion.service;

import com.spendtosales.ingestion.dto.UploadResponse;
import com.spendtosales.ingestion.dto.UploadSummary;
import com.spendtosales.ingestion.entity.StagedRow;
import com.spendtosales.ingestion.entity.Upload;
import com.spendtosales.ingestion.repository.StagedRowRepository;
import com.spendtosales.ingestion.repository.UploadRepository;
import com.spendtosales.ingestion.service.CsvReader.CsvContent;
import com.spendtosales.ingestion.service.CsvReader.CsvRow;
import org.springframework.util.DigestUtils;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class UploadService {

    private static final List<String> DATA_TYPES = List.of("AD_SPEND", "SIGNUPS", "SALES");

    private final UploadRepository uploadRepository;
    private final StagedRowRepository stagedRowRepository;
    private final CsvReader csvReader;

    public UploadService(UploadRepository uploadRepository, StagedRowRepository stagedRowRepository,
                         CsvReader csvReader) {
        this.uploadRepository = uploadRepository;
        this.stagedRowRepository = stagedRowRepository;
        this.csvReader = csvReader;
    }

    // finds an upload, but only if it belongs to this business
    public Upload findForBusiness(UUID uploadId, UUID businessId) {
        Upload upload = uploadRepository.findById(uploadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload not found"));
        // another business's upload gets the same answer, so nobody can find out it exists
        if (!upload.getBusinessId().equals(businessId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload not found");
        }
        return upload;
    }

    // all uploads of this business, newest first
    public List<UploadSummary> list(UUID businessId) {
        List<UploadSummary> result = new ArrayList<>();
        for (Upload upload : uploadRepository.findByBusinessIdOrderByCreatedAtDesc(businessId)) {
            result.add(new UploadSummary(upload.getId(), upload.getFileName(), upload.getDataType(),
                    upload.getStatus(), upload.getTotalRows(), upload.getValidRows(),
                    upload.getRejectedRows(), upload.getCreatedAt()));
        }
        return result;
    }

    @Transactional
    public UploadResponse upload(MultipartFile file, String dataType, UUID businessId, UUID userId) {
        checkInput(file, dataType);

        byte[] bytes = readBytes(file);
        CsvContent csv = csvReader.read(bytes);

        // the same file always has the same hash, even if it was renamed
        String fileHash = DigestUtils.md5DigestAsHex(bytes);
        boolean alreadyImported = uploadRepository.existsByBusinessIdAndFileHashAndStatus(
                businessId, fileHash, "IMPORTED");

        Upload upload = uploadRepository.save(new Upload(businessId, userId, dataType,
                file.getOriginalFilename(), fileHash, csv.headers(), csv.rows().size()));
        saveRows(upload, csv.rows());

        return new UploadResponse(upload.getId(), dataType, upload.getFileName(),
                csv.rows().size(), csv.headers(), preview(csv.rows()), alreadyImported);
    }

    private void checkInput(MultipartFile file, String dataType) {
        if (!DATA_TYPES.contains(dataType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "dataType must be AD_SPEND, SIGNUPS or SALES");
        }
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file is empty");
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read the file");
        }
    }

    private void saveRows(Upload upload, List<CsvRow> rows) {
        List<StagedRow> stagedRows = new ArrayList<>();
        for (CsvRow row : rows) {
            stagedRows.add(new StagedRow(upload.getId(), row.number(), row.values()));
        }
        stagedRowRepository.saveAll(stagedRows);
    }

    // the first 5 rows, so the owner can check the file looks right
    private List<Map<String, String>> preview(List<CsvRow> rows) {
        List<Map<String, String>> result = new ArrayList<>();
        for (CsvRow row : rows.subList(0, Math.min(5, rows.size()))) {
            result.add(row.values());
        }
        return result;
    }
}