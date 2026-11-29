package com.msintro.resource_processor.services;

import com.msintro.resource_processor.clients.ResourceRestClient;
import com.msintro.resource_processor.clients.SongRestClient;
import com.msintro.resource_processor.dto.IdResponseDto;
import com.msintro.resource_processor.dto.MetadataDto;
import com.msintro.resource_processor.dto.Status;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ResourceKafkaListener {

    private final ResourceService resourceService;
    private final ResourceRestClient resourceRestClient;
    private final SongRestClient songRestClient;
    private final KafkaStatusProducer kafkaStatusProducer;


    @KafkaListener(topics = "resource-topic")
    public void handleResource(ConsumerRecord<String, IdResponseDto> record) {
        IdResponseDto id = record.value();
        log.info("Headers: {}", record.headers());
        log.info("Getting resourceId to topic={}, resourceId={}", "resource-topic", id);
        ResponseEntity<byte[]> recourseResponse = resourceRestClient.getResource(id.getId());
        MetadataDto metadataDto = resourceService.process(recourseResponse.getBody());
        metadataDto.setId(id.getId());
        songRestClient.saveMetadata(metadataDto);
        kafkaStatusProducer.sendStatus(Status.Success, id.getId());
    }
}
