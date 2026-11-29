package ru.oliya.learning.notification.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.oliya.learning.contracts.event.UserEvent;
import ru.oliya.learning.notification.service.NotificationService;

@Component
public class UserEventConsumer {
    private final NotificationService notificationService;
    public UserEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = "user-events",
            groupId = "notification-service-group"
    )

    public void consume(UserEvent event) {
        switch (event.eventType()) {
            case USER_CREATED -> notificationService.handleUserCreated(event);
            case USER_DELETED -> notificationService.handleUserDeleted(event);
        }
    }
}