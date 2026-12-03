package com.msintro.resource_service.services;

import com.msintro.resource_service.dto.Status;
import com.msintro.resource_service.dto.StatusResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StatusKafkaListener {

    private final ResourceService resourceService;
    @Value("${kafka.topic.status}")
    private String topic;


    @KafkaListener(topics = "${kafka.topic.status}")
    public void handleStatus(@Payload StatusResponseDto statusResponseDto){
        log.info("Getting  to topic={}, resourceId={}, status={}",
                topic, statusResponseDto.getId(), statusResponseDto.getStatus());
        if (statusResponseDto.getStatus().equals(Status.Success)){
            resourceService.updateStatus(statusResponseDto.getId());
        }
    }

}
