package com.stratosphere.application.port;

/**
 * Outbound port for notification delivery. Implementations live in
 * {@code infrastructure.notification}. Designed to be extensible — adding
 * SMS / WhatsApp / Push is implementing this interface and providing
 * the channel-specific bean.
 */
public interface NotificationSender {

    Channel channel();

    void send(String recipient, String subject, String body);

    enum Channel {
        EMAIL,
        IN_APP,
        SMS,
        WHATSAPP,
        PUSH
    }
}
