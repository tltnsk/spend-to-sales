package com.spendtosales.attribution.listener;

import com.spendtosales.attribution.config.RabbitConfig;
import com.spendtosales.attribution.dto.RowsMessage;
import com.spendtosales.attribution.service.RowsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RowsListener {

    private static final Logger log = LoggerFactory.getLogger(RowsListener.class);

    private final RowsService rowsService;

    public RowsListener(RowsService rowsService) {
        this.rowsService = rowsService;
    }

    // Spring calls this for every message in the queue
    @RabbitListener(queues = RabbitConfig.ROWS_QUEUE)
    public void receive(RowsMessage message) {
        log.info("Got batch {} of upload {}: {} {} rows",
                message.batchNumber(), message.uploadId(), message.rows().size(), message.dataType());
        rowsService.saveBatch(message);
    }
}
