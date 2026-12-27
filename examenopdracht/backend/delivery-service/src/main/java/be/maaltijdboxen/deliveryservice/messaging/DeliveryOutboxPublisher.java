package be.maaltijdboxen.deliveryservice.messaging;

import be.maaltijdboxen.deliveryservice.domain.DeliveryOutboxEvent;
import be.maaltijdboxen.deliveryservice.repo.DeliveryOutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

@Component
public class DeliveryOutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(DeliveryOutboxPublisher.class);

    private final DeliveryOutboxEventRepository outboxEvents;
    private final RabbitTemplate rabbitTemplate;

    public DeliveryOutboxPublisher(DeliveryOutboxEventRepository outboxEvents, RabbitTemplate rabbitTemplate) {
        this.outboxEvents = outboxEvents;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${delivery.outbox.poll-delay-ms:2000}")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void publishPending() {
        List<DeliveryOutboxEvent> pending = outboxEvents.findTop50ByPublishedAtIsNullOrderByOccurredAtAsc();
        for (DeliveryOutboxEvent event : pending) {
            try {
                Message message = MessageBuilder
                        .withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setMessageId(event.getEventId().toString())
                        .build();
                rabbitTemplate.send(MessagingNames.EXCHANGE, event.getEventType(), message);
                event.markPublished(Instant.now());
            } catch (RuntimeException ex) {
                event.incrementAttempts();
                log.warn("Kan delivery-outbox-event {} ({}) nog niet versturen (poging {}): {}",
                        event.getEventId(), event.getEventType(), event.getAttempts(), ex.getMessage());
            }
        }
    }
}
