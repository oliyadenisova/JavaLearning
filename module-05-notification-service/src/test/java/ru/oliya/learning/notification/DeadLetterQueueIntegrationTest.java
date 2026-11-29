package ru.oliya.learning.notification;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import ru.oliya.learning.contracts.event.UserEvent;
import ru.oliya.learning.contracts.event.UserEventType;
import ru.oliya.learning.notification.email.EmailService;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@Testcontainers
class DeadLetterQueueIntegrationTest {

    @Container
    static final KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("apache/kafka:4.1.1"));

    @MockitoBean
    private EmailService emailService;

    @Autowired
    private KafkaTemplate<String, UserEvent> kafkaTemplate;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.producer.key-serializer", () -> "org.apache.kafka.common.serialization.StringSerializer");
        registry.add("spring.kafka.producer.value-serializer", JacksonJsonSerializer.class::getName);
    }

    @Test
    void shouldSendFailedEventToDeadLetterTopic() throws Exception {
        String email = "failed-user@example.com";
        doThrow(new RuntimeException("SMTP server is unavailable")).when(emailService).sendEmail(email,
                        "Добро пожаловать!",
                        "Здравствуйте! Ваш аккаунт успешно создан.");

        UserEvent event = new UserEvent(UserEventType.USER_CREATED, 200L, email, Instant.now());
        kafkaTemplate.send("user-events", email, event).get();
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "dlq-integration-test");
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
            consumer.subscribe(List.of("user-events.DLT"));
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(20));
            assertFalse(records.isEmpty(), "DLQ должен содержать сообщение");
            String receivedMessage = records.iterator().next().value();
            assertTrue(receivedMessage.contains(email),
                    "В DLQ должно попасть исходное событие с email пользователя");
            verify(emailService, times(4)).sendEmail(email,
                    "Добро пожаловать!",
                    "Здравствуйте! Ваш аккаунт успешно создан.");
        }
    }
}
