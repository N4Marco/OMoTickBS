package com.n4marco.omotickbsserver.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String BRAND_EXCHANGE             = "brand.exchange";
    public static final String BRAND_NOTIFICATION_QUEUE   = "brand.notification";
    public static final String BRAND_NOTIFICATION_ROUTING_KEY = "brand.notification";

    public static final String CINEMA_KYB_EXCHANGE              = "cinema.exchange";
    public static final String CINEMA_KYB_NOTIFICATION_QUEUE    = "cinema.kyb.notification";
    public static final String CINEMA_KYB_NOTIFICATION_ROUTING_KEY = "cinema.kyb.notification";

    // ─── Exchange ─────────────────────────────────────────────────────────────

    @Bean
    public TopicExchange brandExchange() {
        return new TopicExchange(BRAND_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange cinemaKybExchange() {
        return new TopicExchange(CINEMA_KYB_EXCHANGE, true, false);
    }

    // ─── Queues ───────────────────────────────────────────────────────────────

    @Bean
    public Queue brandNotificationQueue() {
        return QueueBuilder.durable(BRAND_NOTIFICATION_QUEUE).build();
    }

    @Bean
    public Queue cinemaKybNotificationQueue() {
        return QueueBuilder.durable(CINEMA_KYB_NOTIFICATION_QUEUE).build();
    }

    // ─── Bindings ─────────────────────────────────────────────────────────────

    @Bean
    public Binding brandNotificationBinding(Queue brandNotificationQueue, TopicExchange brandExchange) {
        return BindingBuilder
                .bind(brandNotificationQueue)
                .to(brandExchange)
                .with(BRAND_NOTIFICATION_ROUTING_KEY);
    }

    @Bean
    public Binding cinemaKybNotificationBinding(Queue cinemaKybNotificationQueue, TopicExchange cinemaKybExchange) {
        return BindingBuilder
                .bind(cinemaKybNotificationQueue)
                .to(cinemaKybExchange)
                .with(CINEMA_KYB_NOTIFICATION_ROUTING_KEY);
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
