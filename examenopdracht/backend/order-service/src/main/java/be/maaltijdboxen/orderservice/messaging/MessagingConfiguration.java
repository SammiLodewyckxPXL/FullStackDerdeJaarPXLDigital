package be.maaltijdboxen.orderservice.messaging;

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
    public Queue orderDeliveryStatusChangedQueue() {
        return QueueBuilder.durable(MessagingNames.QUEUE_DELIVERY_STATUS_CHANGED).build();
    }

    @Bean
    public Binding orderDeliveryStatusChangedBinding(Queue orderDeliveryStatusChangedQueue,
                                                    TopicExchange mealboxExchange) {
        return BindingBuilder.bind(orderDeliveryStatusChangedQueue).to(mealboxExchange)
                .with(MessagingNames.ROUTING_DELIVERY_STATUS_CHANGED);
    }
}
