package be.maaltijdboxen.inventoryservice.messaging;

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
    public Queue inventoryOrderConfirmedQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_ORDER_CONFIRMED).build();
    }

    @Bean
    public Queue inventoryOrderCancelledQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_ORDER_CANCELLED).build();
    }

    @Bean
    public Queue inventoryDeliveryStatusChangedQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_DELIVERY_STATUS_CHANGED).build();
    }

    @Bean
    public Binding inventoryOrderConfirmedBinding(Queue inventoryOrderConfirmedQueue, TopicExchange mealboxExchange) {
        return BindingBuilder.bind(inventoryOrderConfirmedQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_ORDER_CONFIRMED);
    }

    @Bean
    public Binding inventoryOrderCancelledBinding(Queue inventoryOrderCancelledQueue, TopicExchange mealboxExchange) {
        return BindingBuilder.bind(inventoryOrderCancelledQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_ORDER_CANCELLED);
    }

    @Bean
    public Binding inventoryDeliveryStatusChangedBinding(Queue inventoryDeliveryStatusChangedQueue,
                                                        TopicExchange mealboxExchange) {
        return BindingBuilder.bind(inventoryDeliveryStatusChangedQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_DELIVERY_STATUS_CHANGED);
    }
}
