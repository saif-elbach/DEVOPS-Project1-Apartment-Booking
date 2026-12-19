package com.unibz.apartments.messaging;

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

    /** Durable queue: booking events published while this service is down wait here until it is back. */
    @Bean Queue bookingEventsQueue() { return QueueBuilder.durable(Events.BOOKINGS_QUEUE).build(); }

    @Bean Binding bookingBinding(Queue bookingEventsQueue, TopicExchange bookingExchange) {
        return BindingBuilder.bind(bookingEventsQueue).to(bookingExchange).with("booking.#");
    }

    @Bean MessageConverter jsonConverter(ObjectMapper mapper) {
        Jackson2JsonMessageConverter c = new Jackson2JsonMessageConverter(mapper);
        c.setAlwaysConvertToInferredType(true); // use the listener's parameter type, not the sender's class name
        return c;
    }
}
