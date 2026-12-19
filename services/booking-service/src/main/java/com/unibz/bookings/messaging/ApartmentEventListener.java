package com.unibz.bookings.messaging;

import com.unibz.bookings.domain.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ApartmentEventListener {
    private static final Logger log = LoggerFactory.getLogger(ApartmentEventListener.class);
    private final BookingService bookings;

    public ApartmentEventListener(BookingService bookings) { this.bookings = bookings; }

    @RabbitListener(queues = Events.APARTMENTS_QUEUE)
    public void on(Events.ApartmentDeleted e) {
        log.info("received apartment.deleted id={}", e.apartmentId());
        bookings.apartmentDeleted(e.apartmentId());
    }
}
