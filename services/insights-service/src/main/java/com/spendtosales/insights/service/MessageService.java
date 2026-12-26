package com.spendtosales.insights.service;

import com.spendtosales.insights.dto.MessageResponse;
import com.spendtosales.insights.entity.CustomerGroup;
import com.spendtosales.insights.entity.GroupMessage;
import com.spendtosales.insights.repository.GroupMessageRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class MessageService {

    private final MessageWriter messageWriter;
    private final GroupMessageRepository messageRepository;

    public MessageService(MessageWriter messageWriter, GroupMessageRepository messageRepository) {
        this.messageWriter = messageWriter;
        this.messageRepository = messageRepository;
    }

    // write a message for this group and save it
    public MessageResponse create(UUID businessId, CustomerGroup group, String offer) {
        String text = messageWriter.write(group, offer);
        GroupMessage message = messageRepository.save(new GroupMessage(businessId, group, text));
        return MessageResponse.from(message);
    }

    // the messages we already wrote, newest first
    public List<MessageResponse> list(UUID businessId) {
        return messageRepository.findByBusinessIdOrderByCreatedAtDesc(businessId).stream()
                .map(MessageResponse::from)
                .toList();
    }
}