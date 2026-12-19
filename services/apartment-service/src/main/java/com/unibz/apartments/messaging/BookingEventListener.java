package com.unibz.apartments.messaging;

import com.unibz.apartments.domain.BookedPeriod;
import com.unibz.apartments.domain.BookedPeriodRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the local copy of booked periods in sync with booking-service. Idempotent (save = upsert by bookingId). */
@Component
public class BookingEventListener {
    private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);
    private final BookedPeriodRepository periods;

    public BookingEventListener(BookedPeriodRepository periods) { this.periods = periods; }

    @Transactional
    @RabbitListener(queues = Events.BOOKINGS_QUEUE)
    public void on(Events.BookingEvent e) {
        log.info("received booking.{} bookingId={} apartmentId={}", e.type().toLowerCase(), e.bookingId(), e.apartmentId());
        if ("CANCELLED".equals(e.type())) {
            periods.deleteById(e.bookingId());
        } else {
            periods.save(new BookedPeriod(e.bookingId(), e.apartmentId(), e.startDate(), e.endDate()));
        }
    }
}
