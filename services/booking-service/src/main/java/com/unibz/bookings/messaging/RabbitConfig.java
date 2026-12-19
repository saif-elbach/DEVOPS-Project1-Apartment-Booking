package com.unibz.bookings.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    @Bean TopicExchange bookingExchange() { return new TopicExchange(Events.BOOKING_EXCHANGE, true, false); }
    @Bean TopicExchange apartmentExchange() { return new TopicExchange(Events.APARTMENT_EXCHANGE, true, false); }
    @Bean Queue apartmentEventsQueue() { return QueueBuilder.durable(Events.APARTMENTS_QUEUE).build(); }

    @Bean Binding apartmentBinding(Queue apartmentEventsQueue, TopicExchange apartmentExchange) {
        return BindingBuilder.bind(apartmentEventsQueue).to(apartmentExchange).with("apartment.#");
    }

    @Bean MessageConverter jsonConverter(ObjectMapper mapper) {
        Jackson2JsonMessageConverter c = new Jackson2JsonMessageConverter(mapper);
        c.setAlwaysConvertToInferredType(true);
        return c;
    }
}
