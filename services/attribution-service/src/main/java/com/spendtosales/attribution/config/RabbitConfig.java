package com.spendtosales.attribution.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class RabbitConfig {
    // the queue where ingestion puts the clean rows
    public static final String ROWS_QUEUE = "ingestion.rows";

    @Bean
    public Queue rowsQueue() {
        return new Queue(ROWS_QUEUE, true);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
