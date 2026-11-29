package ru.oliya.learning.userservice.messaging;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.oliya.learning.contracts.event.UserEvent;

@Component
public class UserEventProducer {
    private static final String TOPIC = "user-events";
    private final KafkaTemplate<String, UserEvent> kafkaTemplate;
    public UserEventProducer(KafkaTemplate<String, UserEvent> kafkaTemplate)
    {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void send(UserEvent event) {
        kafkaTemplate.send(TOPIC, event.email(), event);
    }
}
