package be.maaltijdboxen.notificationservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MessagingConfiguration {

    @Bean
    public TopicExchange mealboxExchange() {
        return new TopicExchange(MessagingNames.EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationOrderConfirmedQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_ORDER_CONFIRMED).build();
    }

    @Bean
    public Queue notificationOrderCancelledQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_ORDER_CANCELLED).build();
    }

    @Bean
    public Queue notificationDeliveryStatusChangedQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_DELIVERY_STATUS_CHANGED).build();
    }

    @Bean
    public Binding notificationOrderConfirmedBinding(Queue notificationOrderConfirmedQueue,
                                                     TopicExchange mealboxExchange) {
        return BindingBuilder.bind(notificationOrderConfirmedQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_ORDER_CONFIRMED);
    }

    @Bean
    public Binding notificationOrderCancelledBinding(Queue notificationOrderCancelledQueue,
                                                     TopicExchange mealboxExchange) {
        return BindingBuilder.bind(notificationOrderCancelledQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_ORDER_CANCELLED);
    }

    @Bean
    public Binding notificationDeliveryStatusChangedBinding(Queue notificationDeliveryStatusChangedQueue,
                                                            TopicExchange mealboxExchange) {
        return BindingBuilder.bind(notificationDeliveryStatusChangedQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_DELIVERY_STATUS_CHANGED);
    }
}
