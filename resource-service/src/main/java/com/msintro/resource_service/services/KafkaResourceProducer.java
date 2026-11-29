package com.msintro.resource_service.services;

import com.msintro.resource_service.dto.IdResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaResourceProducer {

    private final KafkaTemplate<String, IdResponseDto> kafkaTemplate;

    @Value("${kafka.topic.resource}")
    private String topic;

    @Retryable(
            maxAttempts = 3,
            backoff = @Backoff(
                    delay = 1000,
                    multiplier = 2,
                    maxDelay = 5000
            )
    )
    public void sendMessage(Long id) throws Exception {
        kafkaTemplate
                .send(topic, new IdResponseDto(id))
                .get();
        log.info("Sending resource to topic={}, resourceId={}", topic, id);
    }

}
