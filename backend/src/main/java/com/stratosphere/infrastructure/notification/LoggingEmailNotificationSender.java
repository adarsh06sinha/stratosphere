package com.stratosphere.infrastructure.notification;

import com.stratosphere.application.port.NotificationSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Stub notifier used in local/test profiles. Logs the message instead of sending.
 * Activated when {@code stratosphere.notification.email.enabled=false} (default).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "stratosphere.notification.email.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingEmailNotificationSender implements NotificationSender {

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public void send(String recipient, String subject, String body) {
        log.info("[EMAIL-STUB] to={} subject='{}' bodyLength={}", recipient, subject, body.length());
    }
}
