package com.unibz.apartments;

import com.unibz.apartments.domain.*;
import com.unibz.apartments.messaging.BookingEventListener;
import com.unibz.apartments.messaging.Events;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Booking events received from RabbitMQ change the availability answer. */
@DataJpaTest
class AvailabilityTest {
    @Autowired ApartmentRepository apartments;
    @Autowired BookedPeriodRepository periods;

    final LocalDate d1 = LocalDate.of(2027, 7, 1), d5 = LocalDate.of(2027, 7, 5);

    @Test
    void bookingEventsDriveAvailability() {
        BookingEventListener listener = new BookingEventListener(periods);
        Apartment a = apartments.save(new Apartment("A", "a"));
        Apartment b = apartments.save(new Apartment("B", "b"));

        listener.on(new Events.BookingEvent("CREATED", 1L, a.getId(), d1, d5));
        assertThat(apartments.findAvailable(d1, d5)).extracting(Apartment::getName).containsExactly("B");
        assertThat(apartments.findAvailable(d5, d5.plusDays(2))).hasSize(2); // back-to-back is fine

        listener.on(new Events.BookingEvent("UPDATED", 1L, a.getId(), d5, d5.plusDays(3)));
        assertThat(apartments.findAvailable(d1, d5)).hasSize(2);

        listener.on(new Events.BookingEvent("CANCELLED", 1L, a.getId(), d5, d5.plusDays(3)));
        assertThat(periods.count()).isZero();
    }
}
