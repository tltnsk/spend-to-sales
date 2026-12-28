package com.spendtosales.insights.service;

import com.spendtosales.insights.client.AttributionClient;
import com.spendtosales.insights.client.ChannelNumbers;
import com.spendtosales.insights.dto.AdviceResponse;
import com.spendtosales.insights.entity.Advice;
import com.spendtosales.insights.repository.AdviceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AdviceService {

    private final AttributionClient attributionClient;
    private final AdviceWriter adviceWriter;
    private final AdviceRepository adviceRepository;

    public AdviceService(AttributionClient attributionClient, AdviceWriter adviceWriter,
                         AdviceRepository adviceRepository) {
        this.attributionClient = attributionClient;
        this.adviceWriter = adviceWriter;
        this.adviceRepository = adviceRepository;
    }

    // get the numbers, let the AI explain them and save the text
    public AdviceResponse create(UUID businessId, String token) {
        List<ChannelNumbers> channels = attributionClient.channels(token);
        if (channels.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload your files first.");
        }
        Advice advice = adviceRepository.save(new Advice(businessId, adviceWriter.write(channels)));
        return AdviceResponse.from(advice);
    }

    // the advice we already wrote
    public List<AdviceResponse> list(UUID businessId) {
        return adviceRepository.findByBusinessIdOrderByCreatedAtDesc(businessId).stream()
                .map(AdviceResponse::from)
                .toList();
    }
}