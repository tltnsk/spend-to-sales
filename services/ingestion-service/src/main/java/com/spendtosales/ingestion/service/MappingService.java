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

    // the owner's choice
    // so we don't pass three values to every method
    private record Settings(Map<String, String> columns, String dateFormat, String fileChannel) {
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
        checkColumns(upload, settings);

        List<StagedRow> rows = stagedRowRepository.findByUploadIdOrderByRowNumber(uploadId);
        List<RowError> errors = cleanRows(rows, upload.getDataType(), settings);

        int rejectedRows = errors.size();
        int validRows = rows.size() - rejectedRows;
        upload.saveMapping(settings.columns(), settings.dateFormat(), settings.fileChannel(),
                validRows, rejectedRows);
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
        String fileChannel = isBlank(request.fileChannel()) ? null : cleaner.cleanText(request.fileChannel());
        return new Settings(request.columns(), dateFormat, fileChannel);
    }

    private void checkSettings(Settings settings) {
        try {
            DateTimeFormatter.ofPattern(settings.dateFormat());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "'" + settings.dateFormat() + "' is not a valid dateFormat");
        }
    }

    private void checkColumns(Upload upload, Settings settings) {
        checkKnownFieldsAndColumns(upload, settings.columns());
        checkRequiredFields(upload.getDataType(), settings);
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
    private void checkRequiredFields(String dataType, Settings settings) {
        Map<String, String> columns = settings.columns();
        requireField(columns, "date");
        if (dataType.equals("AD_SPEND")) {
            if (!columns.containsKey("channel") && settings.fileChannel() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Map a column to 'channel' or write one channel for the whole file");
            }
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

        String channel = channel(raw, settings, "channel");
        if (channel.isEmpty()) {
            throw new IllegalArgumentException("channel is missing");
        }
        clean.put("channel", channel);
        clean.put("campaign", cleaner.cleanText(value(raw, settings, "campaign")));
        clean.put("amount", cleaner.cleanAmount(value(raw, settings, "amount")));
        return clean;
    }

    private Map<String, String> cleanSignup(Map<String, String> raw, Settings settings) {
        Map<String, String> clean = new LinkedHashMap<>();
        clean.put("date", cleaner.cleanDate(value(raw, settings, "date"), settings.dateFormat()));

        String email = cleaner.cleanEmail(value(raw, settings, "email"));
        String phone = cleaner.cleanPhone(value(raw, settings, "phone"));
        checkContacts(raw, settings, email, phone);
        if (email.isEmpty() && phone.isEmpty()) {
            throw new IllegalArgumentException("email or phone is required");
        }
        clean.put("email", email);
        clean.put("phone", phone);
        clean.put("name", cleaner.cleanName(value(raw, settings, "name")));

        clean.put("source", channel(raw, settings, "source"));
        return clean;
    }

    private Map<String, String> cleanSale(Map<String, String> raw, Settings settings) {
        Map<String, String> clean = new LinkedHashMap<>();
        clean.put("date", cleaner.cleanDate(value(raw, settings, "date"), settings.dateFormat()));
        clean.put("amount", cleaner.cleanAmount(value(raw, settings, "amount")));

        String email = cleaner.cleanEmail(value(raw, settings, "email"));
        String phone = cleaner.cleanPhone(value(raw, settings, "phone"));
        String name = cleaner.cleanName(value(raw, settings, "name"));
        checkContacts(raw, settings, email, phone);
        if (email.isEmpty() && phone.isEmpty() && name.isEmpty()) {
            throw new IllegalArgumentException("email, phone or name is required");
        }
        clean.put("email", email);
        clean.put("phone", phone);
        clean.put("name", name);
        clean.put("orderId", cleaner.cleanText(value(raw, settings, "orderId")));
        return clean;
    }

    // one channel for the whole file wins over the column
    private String channel(Map<String, String> raw, Settings settings, String field) {
        if (settings.fileChannel() != null) {
            return settings.fileChannel();
        }
        return cleaner.cleanText(value(raw, settings, field));
    }

    // a bad email is ignored if the phone is good, and the other way round
    // if neither is good, the row is rejected, so the owner can fix it
    private void checkContacts(Map<String, String> raw, Settings settings, String email, String phone) {
        String written = (value(raw, settings, "email") + " " + value(raw, settings, "phone")).trim();
        if (email.isEmpty() && phone.isEmpty() && !written.isEmpty()) {
            throw new IllegalArgumentException("'" + cleaner.cleanText(written) + "' is not a valid email or phone");
        }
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
        // Excel sometimes uses special spaces, so we make them normal
        value = value.replaceAll("[\\u00A0\\u202F]", " ").trim();
        // some people write this instead of leaving the cell empty
        if (value.equals("-") || value.equalsIgnoreCase("n/a")) {
            return "";
        }
        return value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
