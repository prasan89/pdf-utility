package com.pdfutil.worker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.spring.pubsub.core.PubSubTemplate;
import com.google.cloud.spring.pubsub.support.BasicAcknowledgeablePubsubMessage;
import com.pdfutil.common.config.AppConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Subscribes to the pdf-jobs Pub/Sub subscription and dispatches jobs to the WorkerService.
 * Only active when spring.cloud.gcp.pubsub.enabled=true (disabled in local profile).
 */
@Component
@ConditionalOnProperty(name = "spring.cloud.gcp.pubsub.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
@Slf4j
public class PubSubConsumer implements ApplicationListener<ContextRefreshedEvent> {

    private final PubSubTemplate pubSubTemplate;
    private final WorkerService workerService;
    private final AppConfig appConfig;
    private final ObjectMapper objectMapper;

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        String subscription = appConfig.getPubsub().getPdfJobsSubscription();
        log.info("Subscribing to Pub/Sub subscription: {}", subscription);

        pubSubTemplate.subscribe(subscription, this::handleMessage);
    }

    private void handleMessage(BasicAcknowledgeablePubsubMessage message) {
        try {
            byte[] data = message.getPubsubMessage().getData().toByteArray();
            @SuppressWarnings("unchecked")
            Map<String, Object> body = objectMapper.readValue(data, Map.class);

            String jobIdStr = (String) body.get("jobId");
            UUID jobId = UUID.fromString(jobIdStr);
            log.info("Received Pub/Sub job message: jobId={}", jobId);

            workerService.processJob(jobId);
            message.ack();
        } catch (Exception e) {
            log.error("Failed to process Pub/Sub message: {}", e.getMessage(), e);
            message.nack();
        }
    }
}
