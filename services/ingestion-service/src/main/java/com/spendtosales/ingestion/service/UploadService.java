package com.spendtosales.ingestion.service;

import com.spendtosales.ingestion.dto.UploadResponse;
import com.spendtosales.ingestion.dto.UploadSummary;
import com.spendtosales.ingestion.entity.StagedRow;
import com.spendtosales.ingestion.entity.Upload;
import com.spendtosales.ingestion.repository.StagedRowRepository;
import com.spendtosales.ingestion.repository.UploadRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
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

    public UploadService(UploadRepository uploadRepository, StagedRowRepository stagedRowRepository) {
        this.uploadRepository = uploadRepository;
        this.stagedRowRepository = stagedRowRepository;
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

        String text = readText(file);
        CsvContent csv = parseCsv(text);
        checkContent(csv);

        Upload upload = saveUpload(file, dataType, businessId, userId, csv);
        saveRows(upload, csv.rows());

        return new UploadResponse(upload.getId(), dataType, upload.getFileName(),
                csv.rows().size(), csv.headers(), preview(csv.rows()));
    }

    // the column names and all rows of a CSV file
    private record CsvContent(List<String> headers, List<Map<String, String>> rows) {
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

    private CsvContent parseCsv(String text) {
        List<String> headers = new ArrayList<>();
        List<Map<String, String>> rows = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(detectDelimiter(text))
                .setHeader()                // the first line has the column names
                .setSkipHeaderRecord(true)  // don't return the header line
                .get();

        try (CSVParser parser = CSVParser.parse(text, format)) {
            headers.addAll(parser.getHeaderNames());
            for (CSVRecord record : parser) {
                rows.add(record.toMap());
            }
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Could not read the file as CSV: " + e.getMessage());
        }
        return new CsvContent(headers, rows);
    }

    private void checkContent(CsvContent csv) {
        // two columns with the same name would overwrite each other
        if (new HashSet<>(csv.headers()).size() != csv.headers().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Every column must have a different name");
        }
        if (csv.rows().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file has no rows");
        }
    }

    private Upload saveUpload(MultipartFile file, String dataType, UUID businessId, UUID userId, CsvContent csv) {
        Upload upload = new Upload(businessId, userId, dataType, file.getOriginalFilename(),
                csv.headers(), csv.rows().size());
        return uploadRepository.save(upload);
    }

    private void saveRows(Upload upload, List<Map<String, String>> rows) {
        List<StagedRow> stagedRows = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            int rowNumber = i + 2; // row 1 is the header
            stagedRows.add(new StagedRow(upload.getId(), rowNumber, rows.get(i)));
        }
        stagedRowRepository.saveAll(stagedRows);
    }

    // the first 5 rows, so the owner can check the file looks right
    private List<Map<String, String>> preview(List<Map<String, String>> rows) {
        return rows.subList(0, Math.min(5, rows.size()));
    }

    private String readText(MultipartFile file) {
        try {
            String text = new String(file.getBytes(), StandardCharsets.UTF_8);
            // Excel sometimes puts an invisible character at the start of the file
            if (text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
            return text;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read the file");
        }
    }

    // excel can use either ";" or "," between columns
    private char detectDelimiter(String text) {
        String firstLine = text.lines().findFirst().orElse("");

        int semicolons = 0;
        int commas = 0;
        for (char c : firstLine.toCharArray()) {
            if (c == ';') {
                semicolons++;
            } else if (c == ',') {
                commas++;
            }
        }

        if (semicolons > commas) {
            return ';';
        }
        return ',';
    }
}