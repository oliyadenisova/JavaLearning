package ru.oliya.learning.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.oliya.learning.contracts.event.UserEvent;
import ru.oliya.learning.notification.email.EmailService;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public void handleUserCreated(UserEvent event) {
        emailService.sendEmail(event.email(), "Добро пожаловать!", "Здравствуйте! Ваш аккаунт успешно создан.");
        log.info("Приветственное письмо отправлено: email={}", event.email());
    }
    public void handleUserDeleted(UserEvent event) {
        emailService.sendEmail(event.email(), "Ваш аккаунт удалён", "Здравствуйте! Ваш аккаунт был успешно удалён.");
        log.info("Уведомление об удалении отправлено: email={}", event.email());
    }

    private final EmailService emailService;
    public NotificationService(EmailService emailService) {
        this.emailService = emailService;
    }
}
