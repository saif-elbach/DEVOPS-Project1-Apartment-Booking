package com.unibz.apartments.messaging;

import java.time.LocalDate;

/** Message contracts shared (by shape, as JSON) with booking-service. */
public final class Events {
    private Events() {}

    public static final String BOOKING_EXCHANGE = "booking.events";
    public static final String APARTMENT_EXCHANGE = "apartment.events";
    public static final String BOOKINGS_QUEUE = "apartment-service.booking-events";

    /** type = CREATED | UPDATED | CANCELLED */
    public record BookingEvent(String type, Long bookingId, Long apartmentId, LocalDate startDate, LocalDate endDate) {}

    public record ApartmentDeleted(Long apartmentId) {}
}
