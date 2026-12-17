package com.spendtosales.ingestion.controller;

import com.spendtosales.ingestion.dto.MappingRequest;
import com.spendtosales.ingestion.dto.MappingResponse;
import com.spendtosales.ingestion.dto.UploadResponse;
import com.spendtosales.ingestion.dto.UploadSummary;
import com.spendtosales.ingestion.service.MappingService;
import com.spendtosales.ingestion.service.UploadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/uploads")
public class UploadController {

    private final UploadService uploadService;
    private final MappingService mappingService;

    public UploadController(UploadService uploadService, MappingService mappingService) {
        this.uploadService = uploadService;
        this.mappingService = mappingService;
    }

    // upload a CSV file
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UploadResponse upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam("dataType") String dataType,
                                 @AuthenticationPrincipal Jwt jwt) {
        // who is uploading
        UUID businessId = UUID.fromString(jwt.getClaimAsString("businessId"));
        UUID userId = UUID.fromString(jwt.getSubject());

        return uploadService.upload(file, dataType, businessId, userId);
    }

    // say which column is which and clean every row
    @PutMapping("/{id}/mapping")
    public MappingResponse mapping(@PathVariable UUID id,
                                   @Valid @RequestBody MappingRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return mappingService.applyMapping(id, businessId(jwt), request);
    }

    // all uploads of this business
    @GetMapping
    public List<UploadSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return uploadService.list(businessId(jwt));
    }

    private UUID businessId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("businessId"));
    }
}
