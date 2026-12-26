package com.spendtosales.insights.controller;

import com.spendtosales.insights.dto.MessageRequest;
import com.spendtosales.insights.dto.MessageResponse;
import com.spendtosales.insights.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/insights/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    // write a new message for one group
    @PostMapping
    public ResponseEntity<MessageResponse> create(@Valid @RequestBody MessageRequest request,
                                                  @AuthenticationPrincipal Jwt jwt) {
        MessageResponse response = messageService.create(businessId(jwt), request.group(), request.offer());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // all messages of this business
    @GetMapping
    public ResponseEntity<List<MessageResponse>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(messageService.list(businessId(jwt)));
    }

    // get the business from the token
    private UUID businessId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("businessId"));
    }
}