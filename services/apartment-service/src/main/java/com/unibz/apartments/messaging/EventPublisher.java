package com.unibz.apartments.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);
    private final RabbitTemplate rabbit;

    public EventPublisher(RabbitTemplate rabbit) { this.rabbit = rabbit; }

    public void apartmentDeleted(Long id) {
        rabbit.convertAndSend(Events.APARTMENT_EXCHANGE, "apartment.deleted", new Events.ApartmentDeleted(id));
        log.info("published apartment.deleted id={}", id);
    }
}
