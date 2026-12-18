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

    // number of errors we send back, so the answer doesn't get huge
    private static final int MAX_ERRORS = 20;

    // the owner's choices
    // so we don't pass four values to every method
    private record Settings(Map<String, String> columns, String dateFormat,
                            String decimalSeparator, String fileChannel) {
    }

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
        checkNotImported(upload);

        Settings settings = readSettings(request);
        checkSettings(settings);
        checkColumns(upload, settings.columns());

        List<StagedRow> rows = stagedRowRepository.findByUploadIdOrderByRowNumber(uploadId);
        List<RowError> errors = cleanRows(rows, upload.getDataType(), settings);

        int rejectedRows = errors.size();
        int validRows = rows.size() - rejectedRows;
        upload.saveMapping(settings.columns(), settings.dateFormat(), settings.decimalSeparator(),
                settings.fileChannel(), validRows, rejectedRows);
        uploadRepository.save(upload);

        return new MappingResponse(uploadId, validRows, rejectedRows,
                errors.subList(0, Math.min(MAX_ERRORS, errors.size())));
    }

    private void checkNotImported(Upload upload) {
        if (upload.getStatus().equals("IMPORTED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This upload was already imported");
        }
    }

    // the owner's choices
    // we use defaults for the ones left empty
    private Settings readSettings(MappingRequest request) {
        String dateFormat = isBlank(request.dateFormat()) ? "d/M/yyyy" : request.dateFormat();
        String decimalSeparator = isBlank(request.decimalSeparator()) ? "," : request.decimalSeparator();
        String fileChannel = isBlank(request.fileChannel()) ? null : request.fileChannel().trim();
        return new Settings(request.columns(), dateFormat, decimalSeparator, fileChannel);
    }

    private void checkSettings(Settings settings) {
        if (!settings.decimalSeparator().equals(",") && !settings.decimalSeparator().equals(".")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "decimalSeparator must be \",\" or \".\"");
        }
        try {
            DateTimeFormatter.ofPattern(settings.dateFormat());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "'" + settings.dateFormat() + "' is not a valid dateFormat");
        }
    }

    private void checkColumns(Upload upload, Map<String, String> columns) {
        checkKnownFieldsAndColumns(upload, columns);
        checkRequiredFields(upload.getDataType(), columns);
    }

    private void checkKnownFieldsAndColumns(Upload upload, Map<String, String> columns) {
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
    }

    // the fields every row of this type must have
    private void checkRequiredFields(String dataType, Map<String, String> columns) {
        requireField(columns, "date");
        if (dataType.equals("AD_SPEND")) {
            requireField(columns, "channel");
            requireField(columns, "amount");
        } else if (dataType.equals("SIGNUPS")) {
            if (!columns.containsKey("email") && !columns.containsKey("phone")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Map a column to 'email' or 'phone'");
            }
        } else if (dataType.equals("SALES")) {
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

    // cleans every row
    // a bad row is rejected
    private List<RowError> cleanRows(List<StagedRow> rows, String dataType, Settings settings) {
        List<RowError> errors = new ArrayList<>();
        for (StagedRow row : rows) {
            try {
                row.markValid(cleanRow(dataType, row.getRaw(), settings));
            } catch (IllegalArgumentException e) {
                row.markRejected(e.getMessage());
                errors.add(new RowError(row.getRowNumber(), e.getMessage()));
            }
        }
        stagedRowRepository.saveAll(rows);
        return errors;
    }

    // turns one raw row into a clean row with our field names
    private Map<String, String> cleanRow(String dataType, Map<String, String> raw, Settings settings) {
        if (dataType.equals("AD_SPEND")) {
            return cleanAdSpend(raw, settings);
        } else if (dataType.equals("SIGNUPS")) {
            return cleanSignup(raw, settings);
        } else {
            return cleanSale(raw, settings);
        }
    }

    private Map<String, String> cleanAdSpend(Map<String, String> raw, Settings settings) {
        Map<String, String> clean = new LinkedHashMap<>();
        clean.put("date", cleaner.cleanDate(value(raw, settings, "date"), settings.dateFormat()));

        String channel = cleaner.cleanText(value(raw, settings, "channel"));
        if (channel.isEmpty()) {
            throw new IllegalArgumentException("channel is missing");
        }
        clean.put("channel", channel);
        clean.put("campaign", cleaner.cleanText(value(raw, settings, "campaign")));
        clean.put("amount", cleaner.cleanAmount(value(raw, settings, "amount"), settings.decimalSeparator()));
        return clean;
    }

    private Map<String, String> cleanSignup(Map<String, String> raw, Settings settings) {
        Map<String, String> clean = new LinkedHashMap<>();
        clean.put("date", cleaner.cleanDate(value(raw, settings, "date"), settings.dateFormat()));

        String email = cleaner.cleanEmail(value(raw, settings, "email"));
        String phone = cleaner.cleanPhone(value(raw, settings, "phone"));
        if (email.isEmpty() && phone.isEmpty()) {
            throw new IllegalArgumentException("email or phone is required");
        }
        clean.put("email", email);
        clean.put("phone", phone);
        clean.put("name", cleaner.cleanName(value(raw, settings, "name")));

        // one channel for the whole file wins over the source column
        if (settings.fileChannel() != null) {
            clean.put("source", settings.fileChannel());
        } else {
            clean.put("source", cleaner.cleanText(value(raw, settings, "source")));
        }
        return clean;
    }

    private Map<String, String> cleanSale(Map<String, String> raw, Settings settings) {
        Map<String, String> clean = new LinkedHashMap<>();
        clean.put("date", cleaner.cleanDate(value(raw, settings, "date"), settings.dateFormat()));
        clean.put("amount", cleaner.cleanAmount(value(raw, settings, "amount"), settings.decimalSeparator()));

        String email = cleaner.cleanEmail(value(raw, settings, "email"));
        String phone = cleaner.cleanPhone(value(raw, settings, "phone"));
        String name = cleaner.cleanName(value(raw, settings, "name"));
        if (email.isEmpty() && phone.isEmpty() && name.isEmpty()) {
            throw new IllegalArgumentException("email, phone or name is required");
        }
        clean.put("email", email);
        clean.put("phone", phone);
        clean.put("name", name);
        clean.put("orderId", cleaner.cleanText(value(raw, settings, "orderId")));
        return clean;
    }

    // the value of one of our fields in this row, or "" when the field isn't mapped
    private String value(Map<String, String> raw, Settings settings, String field) {
        String column = settings.columns().get(field);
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
