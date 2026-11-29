package ru.oliya.learning.notification;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import ru.oliya.learning.contracts.event.UserEvent;
import ru.oliya.learning.contracts.event.UserEventType;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Testcontainers
public class NotificationFlowIntegrationTest {
    @Container
    static final KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:4.1.1"));

    @RegisterExtension
    static final GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    @BeforeEach
    void configureGreenMailUser() {
        greenMail.setUser("test@example.com", "test", "test");
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.producer.key-serializer", () -> "org.apache.kafka.common.serialization.StringSerializer");
        registry.add("spring.kafka.producer.value-serializer", JacksonJsonSerializer.class::getName);
        registry.add("spring.mail.host", () -> "localhost");
        registry.add("spring.mail.port", () -> ServerSetupTest.SMTP.getPort());
    }

    @Autowired
    private KafkaTemplate<String, UserEvent> kafkaTemplate;

    @Test
    void shouldSendWelcomeEmailWhenUserCreatedEventReceived() throws Exception {
        // Arrange
        String email = "integration-test@example.com";
        UserEvent event = new UserEvent(UserEventType.USER_CREATED, 100L, email, Instant.now());
        // Act
        kafkaTemplate.send("user-events", email, event).get();
        // Assert
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            assertEquals(1, greenMail.getReceivedMessages().length);
            MimeMessage message = greenMail.getReceivedMessages()[0];
            assertEquals("integration-test@example.com", message.getAllRecipients()[0].toString());
            assertEquals("Добро пожаловать!", message.getSubject());
        });
    }

    @Test
    void shouldSendDeletionEmailWhenUserDeletedEventReceived() throws Exception {
        // Arrange
        String email = "deleted-user@example.com";
        UserEvent event = new UserEvent(UserEventType.USER_DELETED, 101L, email, Instant.now());
        // Act
        kafkaTemplate.send("user-events", email, event).get();
        // Assert
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            assertEquals(1, greenMail.getReceivedMessages().length);
            MimeMessage message = greenMail.getReceivedMessages()[0];
            assertEquals(email, message.getAllRecipients()[0].toString());
            assertEquals("Ваш аккаунт удалён", message.getSubject());
        });
    }
}
