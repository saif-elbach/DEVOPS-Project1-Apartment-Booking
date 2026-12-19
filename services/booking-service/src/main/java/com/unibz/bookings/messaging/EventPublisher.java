package com.unibz.bookings.messaging;

import com.unibz.bookings.domain.Booking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);
    private final RabbitTemplate rabbit;

    public EventPublisher(RabbitTemplate rabbit) { this.rabbit = rabbit; }

    public void publish(String type, Booking b) {
        var event = new Events.BookingEvent(type, b.getId(), b.getApartmentId(), b.getStartDate(), b.getEndDate());
        rabbit.convertAndSend(Events.BOOKING_EXCHANGE, "booking." + type.toLowerCase(), event);
        log.info("published booking.{} bookingId={} apartmentId={}", type.toLowerCase(), b.getId(), b.getApartmentId());
    }
}
