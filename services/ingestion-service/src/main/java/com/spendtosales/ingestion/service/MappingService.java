package com.spendtosales.ingestion.service;

import com.spendtosales.ingestion.dto.MappingRequest;
import com.spendtosales.ingestion.dto.MappingResponse;
import com.spendtosales.ingestion.dto.RowError;
import com.spendtosales.ingestion.entity.StagedRow;
import com.spendtosales.ingestion.entity.Upload;
import com.spendtosales.ingestion.repository.StagedRowRepository;
import com.spendtosales.ingestion.repository.UploadRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class MappingService {

    // which of our fields each data type has
    private static final Map<String, List<String>> FIELDS = Map.of(
            "AD_SPEND", List.of("date", "channel", "campaign", "amount"),
            "SIGNUPS", List.of("date", "email", "phone", "name", "source"),
            "SALES", List.of("date", "amount", "email", "phone", "name", "orderId")
    );

    private final UploadService uploadService;
    private final UploadRepository uploadRepository;
    private final StagedRowRepository stagedRowRepository;
    private final ValueCleaner cleaner;

    public MappingService(UploadService uploadService, UploadRepository uploadRepository,
                          StagedRowRepository stagedRowRepository, ValueCleaner cleaner) {
        this.uploadService = uploadService;
        this.uploadRepository = uploadRepository;
        this.stagedRowRepository = stagedRowRepository;
        this.cleaner = cleaner;
    }

    // the mapping, the cleaned rows and the counts are saved together, or nothing is saved
    @Transactional
    public MappingResponse applyMapping(UUID uploadId, UUID businessId, MappingRequest request) {
        Upload upload = uploadService.findForBusiness(uploadId, businessId);
        if (upload.getStatus().equals("IMPORTED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This upload was already imported");
        }

        String dateFormat = isBlank(request.dateFormat()) ? "d/M/yyyy" : request.dateFormat();
        String decimalSeparator = isBlank(request.decimalSeparator()) ? "," : request.decimalSeparator();
        String fileChannel = isBlank(request.fileChannel()) ? null : request.fileChannel().trim();
        Map<String, String> columns = request.columns();

        checkSettings(dateFormat, decimalSeparator);
        checkColumns(upload, columns);

        // clean every row; a bad row is rejected on its own, the rest carry on
        List<StagedRow> rows = stagedRowRepository.findByUploadIdOrderByRowNumber(uploadId);
        int validRows = 0;
        int rejectedRows = 0;
        List<RowError> errors = new ArrayList<>();

        for (StagedRow row : rows) {
            try {
                Map<String, String> clean = cleanRow(upload.getDataType(), row.getRaw(), columns,
                        dateFormat, decimalSeparator, fileChannel);
                row.markValid(clean);
                validRows++;
            } catch (IllegalArgumentException e) {
                row.markRejected(e.getMessage());
                rejectedRows++;
                if (errors.size() < 20) {
                    errors.add(new RowError(row.getRowNumber(), e.getMessage()));
                }
            }
        }
        stagedRowRepository.saveAll(rows);

        upload.saveMapping(columns, dateFormat, decimalSeparator, fileChannel, validRows, rejectedRows);
        uploadRepository.save(upload);

        return new MappingResponse(uploadId, validRows, rejectedRows, errors);
    }

    private void checkSettings(String dateFormat, String decimalSeparator) {
        if (!decimalSeparator.equals(",") && !decimalSeparator.equals(".")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "decimalSeparator must be \",\" or \".\"");
        }
        try {
            DateTimeFormatter.ofPattern(dateFormat);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'" + dateFormat + "' is not a valid dateFormat");
        }
    }

    private void checkColumns(Upload upload, Map<String, String> columns) {
        List<String> allowedFields = FIELDS.get(upload.getDataType());

        for (Map.Entry<String, String> entry : columns.entrySet()) {
            if (!allowedFields.contains(entry.getKey())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Unknown field '" + entry.getKey() + "'. Allowed: " + allowedFields);
            }
            if (!upload.getHeaders().contains(entry.getValue())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Column '" + entry.getValue() + "' is not in the file");
            }
        }

        // the fields every row of this type must have
        requireField(columns, "date");
        if (upload.getDataType().equals("AD_SPEND")) {
            requireField(columns, "channel");
            requireField(columns, "amount");
        } else if (upload.getDataType().equals("SIGNUPS")) {
            if (!columns.containsKey("email") && !columns.containsKey("phone")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Map a column to 'email' or 'phone'");
            }
        } else if (upload.getDataType().equals("SALES")) {
            requireField(columns, "amount");
            if (!columns.containsKey("email") && !columns.containsKey("phone") && !columns.containsKey("name")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Map a column to 'email', 'phone' or 'name'");
            }
        }
    }

    private void requireField(Map<String, String> columns, String field) {
        if (!columns.containsKey(field)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Map a column to '" + field + "'");
        }
    }

    // turns one raw row into a clean row with our field names, or throws why it can't
    private Map<String, String> cleanRow(String dataType, Map<String, String> raw, Map<String, String> columns,
                                         String dateFormat, String decimalSeparator, String fileChannel) {
        Map<String, String> clean = new LinkedHashMap<>();
        clean.put("date", cleaner.cleanDate(value(raw, columns, "date"), dateFormat));

        if (dataType.equals("AD_SPEND")) {
            String channel = cleaner.cleanText(value(raw, columns, "channel"));
            if (channel.isEmpty()) {
                throw new IllegalArgumentException("channel is missing");
            }
            clean.put("channel", channel);
            clean.put("campaign", cleaner.cleanText(value(raw, columns, "campaign")));
            clean.put("amount", cleaner.cleanAmount(value(raw, columns, "amount"), decimalSeparator));

        } else if (dataType.equals("SIGNUPS")) {
            String email = cleaner.cleanEmail(value(raw, columns, "email"));
            String phone = cleaner.cleanPhone(value(raw, columns, "phone"));
            if (email.isEmpty() && phone.isEmpty()) {
                throw new IllegalArgumentException("email or phone is required");
            }
            clean.put("email", email);
            clean.put("phone", phone);
            clean.put("name", cleaner.cleanName(value(raw, columns, "name")));
            // one channel for the whole file wins over the source column
            if (fileChannel != null) {
                clean.put("source", fileChannel);
            } else {
                clean.put("source", cleaner.cleanText(value(raw, columns, "source")));
            }

        } else if (dataType.equals("SALES")) {
            clean.put("amount", cleaner.cleanAmount(value(raw, columns, "amount"), decimalSeparator));
            String email = cleaner.cleanEmail(value(raw, columns, "email"));
            String phone = cleaner.cleanPhone(value(raw, columns, "phone"));
            String name = cleaner.cleanName(value(raw, columns, "name"));
            if (email.isEmpty() && phone.isEmpty() && name.isEmpty()) {
                throw new IllegalArgumentException("email, phone or name is required");
            }
            clean.put("email", email);
            clean.put("phone", phone);
            clean.put("name", name);
            clean.put("orderId", cleaner.cleanText(value(raw, columns, "orderId")));
        }
        return clean;
    }

    // the value of one of our fields in this row, or "" when the field isn't mapped
    private String value(Map<String, String> raw, Map<String, String> columns, String field) {
        String column = columns.get(field);
        if (column == null) {
            return "";
        }
        String value = raw.get(column);
        if (value == null) {
            return "";
        }
        return value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}