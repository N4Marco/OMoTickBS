package com.n4marco.omotickbsserver.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Khai báo RabbitMQ Exchange, Queue và Binding cho domain Brand.
 *
 * <p>Topology:
 * <ul>
 *   <li>Exchange: {@value BRAND_EXCHANGE} (topic, durable)</li>
 *   <li>Queue: {@value BRAND_NOTIFICATION_QUEUE} — nhận thông báo event của Brand
 *              (approve / reject / submit). Consumer BE-030 sẽ xử lý queue này.</li>
 * </ul>
 */
@Configuration
public class RabbitMQConfig {

    public static final String BRAND_EXCHANGE             = "brand.exchange";
    public static final String BRAND_NOTIFICATION_QUEUE   = "brand.notification";
    public static final String BRAND_NOTIFICATION_ROUTING_KEY = "brand.notification";

    // ─── Exchange ─────────────────────────────────────────────────────────────

    @Bean
    public TopicExchange brandExchange() {
        return new TopicExchange(BRAND_EXCHANGE, /* durable */ true, /* autoDelete */ false);
    }

    // ─── Queues ───────────────────────────────────────────────────────────────

    @Bean
    public Queue brandNotificationQueue() {
        return QueueBuilder.durable(BRAND_NOTIFICATION_QUEUE).build();
    }

    // ─── Bindings ─────────────────────────────────────────────────────────────

    @Bean
    public Binding brandNotificationBinding(Queue brandNotificationQueue, TopicExchange brandExchange) {
        return BindingBuilder
                .bind(brandNotificationQueue)
                .to(brandExchange)
                .with(BRAND_NOTIFICATION_ROUTING_KEY);
    }

    // ─── Message converter (JSON) ─────────────────────────────────────────────

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jacksonMessageConverter());
        return template;
    }
}
