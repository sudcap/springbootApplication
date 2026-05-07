package com.example.demo;

import com.azure.messaging.eventhubs.EventData;
import com.azure.messaging.eventhubs.EventHubClientBuilder;
import com.azure.messaging.eventhubs.EventHubProducerClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Service for publishing telemetry events to Azure Event Hubs
 */
@Service
public class EventHubPublisher {

    private static final Logger logger = LoggerFactory.getLogger(EventHubPublisher.class);

    @Value("${azure.eventhub.connection-string:}")
    private String connectionString;

    @Value("${azure.eventhub.event-hub-name:sre-telemetry}")
    private String eventHubName;

    private EventHubProducerClient producerClient;
    private ObjectMapper objectMapper;

    public void init() {
        objectMapper = new ObjectMapper();
        
        if (connectionString != null && !connectionString.isEmpty()) {
            try {
                producerClient = new EventHubClientBuilder()
                        .connectionString(connectionString)
                        .buildProducerClient();
                logger.info("Event Hub Producer initialized for: {}", eventHubName);
            } catch (Exception e) {
                logger.error("Failed to initialize Event Hub Producer", e);
                producerClient = null;
            }
        } else {
            logger.warn("Event Hub connection string not configured. Telemetry will not be sent to Event Hub.");
        }
    }

    /**
     * Publish a SRETelemetryEvent to Event Hub
     */
    public void publishEvent(SRETelemetryEvent event) {
        if (producerClient == null) {
            logger.debug("Event Hub Producer not initialized. Event not published: {}", event);
            init(); // Try to initialize
            if (producerClient == null) {
                return;
            }
        }

        try {
            String jsonEvent = objectMapper.writeValueAsString(event);
            EventData eventData = new EventData(jsonEvent);
            
            // Send as a batch (EventHub requires batch API)
            List<EventData> batch = new ArrayList<>();
            batch.add(eventData);
            producerClient.send(batch);
            
            logger.debug("Event published to Event Hub: {}", jsonEvent);
        } catch (Exception e) {
            logger.error("Failed to publish event to Event Hub", e);
        }
    }

    public void shutdown() {
        if (producerClient != null) {
            producerClient.close();
            logger.info("Event Hub Producer closed");
        }
    }
}
