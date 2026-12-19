package com.unibz.bookings.domain;

import com.unibz.bookings.api.ApiException;
import com.unibz.bookings.client.ApartmentClient;
import com.unibz.bookings.messaging.EventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Rules: endDate after startDate; apartment must exist; no overlap per apartment.
 * Every change is published to RabbitMQ (frequent data -> asynchronous).
 */
@Service
public class BookingService {
    private final BookingRepository bookings;
    private final KnownApartmentRepository known;
    private final ApartmentClient apartments;
    private final EventPublisher events;

    public BookingService(BookingRepository bookings, KnownApartmentRepository known,
                          ApartmentClient apartments, EventPublisher events) {
        this.bookings = bookings; this.known = known; this.apartments = apartments; this.events = events;
    }

    public List<Booking> all(Long apartmentId) {
        return apartmentId == null ? bookings.findAll() : bookings.findByApartmentIdOrderByStartDate(apartmentId);
    }

    public Booking get(Long id) {
        return bookings.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found: " + id));
    }

    static void validate(LocalDate start, LocalDate end) {
        if (start == null || end == null) throw new ApiException(HttpStatus.BAD_REQUEST, "startDate and endDate are required");
        if (!end.isAfter(start)) throw new ApiException(HttpStatus.BAD_REQUEST, "endDate must be after startDate");
    }

    void requireApartment(Long apartmentId) {
        if (known.existsById(apartmentId)) return;               // cached: no remote call
        ApartmentClient.ApartmentDto a = apartments.find(apartmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment not found: " + apartmentId));
        known.insertIfAbsent(a.id(), a.name());
    }

    @Transactional
    public Booking create(Long apartmentId, String guest, LocalDate start, LocalDate end) {
        validate(start, end);
        requireApartment(apartmentId);
        known.lockById(apartmentId);   // serialise bookings of this apartment until commit
        if (bookings.overlaps(apartmentId, start, end, null)) {
            throw new ApiException(HttpStatus.CONFLICT, "Apartment is already booked for the specified dates");
        }
        Booking b = bookings.save(new Booking(apartmentId, guest.trim(), start, end));
        events.publish("CREATED", b);
        return b;
    }

    @Transactional
    public Booking reschedule(Long id, LocalDate start, LocalDate end) {
        Booking b = get(id);
        validate(start, end);
        known.lockById(b.getApartmentId());
        if (bookings.overlaps(b.getApartmentId(), start, end, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "New dates conflict with an existing booking");
        }
        b.setStartDate(start);
        b.setEndDate(end);
        events.publish("UPDATED", b);
        return bookings.save(b);
    }

    @Transactional
    public void cancel(Long id) {
        Booking b = get(id);
        bookings.delete(b);
        events.publish("CANCELLED", b);
    }

    /** Reaction to apartment.deleted: drop its bookings and the cache entry. */
    @Transactional
    public void apartmentDeleted(Long apartmentId) {
        known.deleteById(apartmentId);
        for (Booking b : bookings.findByApartmentId(apartmentId)) {
            bookings.delete(b);
            events.publish("CANCELLED", b);
        }
    }
}
