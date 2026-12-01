package be.maaltijdboxen.orderservice.messaging;

import be.maaltijdboxen.orderservice.domain.OutboxEvent;
import be.maaltijdboxen.orderservice.repo.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository outboxEvents;
    private final RabbitTemplate rabbitTemplate;

    public OutboxPublisher(OutboxEventRepository outboxEvents, RabbitTemplate rabbitTemplate) {
        this.outboxEvents = outboxEvents;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${order.outbox.poll-delay-ms:2000}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> pending = outboxEvents.findTop50ByPublishedAtIsNullOrderByOccurredAtAsc();
        for (OutboxEvent event : pending) {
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
                log.warn("Kan outbox-event {} ({}) nog niet versturen (poging {}): {}",
                        event.getEventId(), event.getEventType(), event.getAttempts(), ex.getMessage());
            }
        }
    }
}
