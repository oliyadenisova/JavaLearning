package ru.oliya.learning.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic deadLetterTopic() {
        return new NewTopic(
                "user-events.DLT",
                1,
                (short) 1
        );
    }
}
