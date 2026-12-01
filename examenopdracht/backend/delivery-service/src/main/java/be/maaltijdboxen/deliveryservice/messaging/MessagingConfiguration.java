package be.maaltijdboxen.deliveryservice.messaging;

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
    public Queue deliveryOrderConfirmedQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_ORDER_CONFIRMED).build();
    }

    @Bean
    public Queue deliveryOrderCancelledQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_ORDER_CANCELLED).build();
    }

    @Bean
    public Binding deliveryOrderConfirmedBinding(Queue deliveryOrderConfirmedQueue, TopicExchange mealboxExchange) {
        return BindingBuilder.bind(deliveryOrderConfirmedQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_ORDER_CONFIRMED);
    }

    @Bean
    public Binding deliveryOrderCancelledBinding(Queue deliveryOrderCancelledQueue, TopicExchange mealboxExchange) {
        return BindingBuilder.bind(deliveryOrderCancelledQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_ORDER_CANCELLED);
    }
}
