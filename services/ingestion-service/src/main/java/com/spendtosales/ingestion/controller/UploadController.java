package com.spendtosales.ingestion.controller;

import com.spendtosales.ingestion.dto.MappingRequest;
import com.spendtosales.ingestion.dto.MappingResponse;
import com.spendtosales.ingestion.dto.UploadResponse;
import com.spendtosales.ingestion.dto.UploadSummary;
import com.spendtosales.ingestion.service.MappingService;
import com.spendtosales.ingestion.service.UploadService;
import com.spendtosales.ingestion.dto.ImportResponse;
import com.spendtosales.ingestion.service.ImportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/uploads")
public class UploadController {

    private final UploadService uploadService;
    private final MappingService mappingService;
    private final ImportService importService;

    public UploadController(UploadService uploadService, MappingService mappingService,
                            ImportService importService) {
        this.uploadService = uploadService;
        this.mappingService = mappingService;
        this.importService = importService;
    }

    // upload a CSV file
    @PostMapping
    public ResponseEntity<UploadResponse> upload(@RequestParam("file") MultipartFile file,
                                                 @RequestParam("dataType") String dataType,
                                                 @AuthenticationPrincipal Jwt jwt) {
        // who is uploading
        UUID userId = UUID.fromString(jwt.getSubject());

        UploadResponse response = uploadService.upload(file, dataType, businessId(jwt), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // say which column is which and clean every row
    @PutMapping("/{id}/mapping")
    public ResponseEntity<MappingResponse> mapping(@PathVariable UUID id,
                                                   @Valid @RequestBody MappingRequest request,
                                                   @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(mappingService.applyMapping(id, businessId(jwt), request));
    }

    // send the valid rows to attribution
    @PostMapping("/{id}/import")
    public ResponseEntity<ImportResponse> importRows(@PathVariable UUID id,
                                                     @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(importService.importRows(id, businessId(jwt)));
    }

    // all uploads of this business
    @GetMapping
    public ResponseEntity<List<UploadSummary>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(uploadService.list(businessId(jwt)));
    }

    private UUID businessId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("businessId"));
    }
}
