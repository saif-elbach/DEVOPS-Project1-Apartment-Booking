package com.unibz.bookings.messaging;

import java.time.LocalDate;

/** Message contracts shared (by shape, as JSON) with apartment-service. */
public final class Events {
    private Events() {}

    public static final String BOOKING_EXCHANGE = "booking.events";
    public static final String APARTMENT_EXCHANGE = "apartment.events";
    public static final String APARTMENTS_QUEUE = "booking-service.apartment-events";

    /** type = CREATED | UPDATED | CANCELLED */
    public record BookingEvent(String type, Long bookingId, Long apartmentId, LocalDate startDate, LocalDate endDate) {}

    public record ApartmentDeleted(Long apartmentId) {}
}
