package com.unibz.booking.repository;

import com.unibz.booking.entity.Apartment;
import com.unibz.booking.entity.Booking;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Checks the overlap JPQL query against a real (in-memory H2) database. */
@DataJpaTest
class BookingRepositoryTest {

    @Autowired ApartmentRepository apartments;
    @Autowired BookingRepository bookings;

    private Apartment a, b;
    private final LocalDate mar1 = LocalDate.of(2027, 3, 1), mar5 = LocalDate.of(2027, 3, 5);

    @BeforeEach
    void seed() {
        a = apartments.save(new Apartment("A", "addr A"));
        b = apartments.save(new Apartment("B", "addr B"));
        bookings.save(new Booking(a, "Anna", mar1, mar5)); // nights 1,2,3,4 March
    }

    @Test
    void overlappingRangeIsDetected() {
        assertThat(bookings.hasOverlappingBooking(a.getId(), mar1.plusDays(2), mar5.plusDays(3), null)).isTrue();
    }

    @Test
    void backToBackStaysDoNotOverlap() {
        // checkout 5 March, next check-in 5 March: allowed
        assertThat(bookings.hasOverlappingBooking(a.getId(), mar5, mar5.plusDays(2), null)).isFalse();
    }

    @Test
    void otherApartmentIsUnaffected() {
        assertThat(bookings.hasOverlappingBooking(b.getId(), mar1, mar5, null)).isFalse();
    }

    @Test
    void availabilitySearchExcludesBookedApartment() {
        assertThat(apartments.findAvailableApartments(mar1, mar5)).extracting(Apartment::getName).containsExactly("B");
        assertThat(apartments.findAvailableApartments(mar5, mar5.plusDays(1))).hasSize(2);
    }
}
