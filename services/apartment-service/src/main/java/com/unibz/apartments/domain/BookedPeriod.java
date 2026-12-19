package com.unibz.apartments.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * Local read-only copy of a booking, kept up to date from booking-service events (RabbitMQ).
 * It lets this service answer availability searches without calling booking-service.
 */
@Entity
@Table(name = "booked_periods")
public class BookedPeriod {
    @Id private Long bookingId;
    @Column(nullable = false) private Long apartmentId;
    @Column(nullable = false) private LocalDate startDate;
    @Column(nullable = false) private LocalDate endDate;

    public BookedPeriod() {}
    public BookedPeriod(Long bookingId, Long apartmentId, LocalDate startDate, LocalDate endDate) {
        this.bookingId = bookingId; this.apartmentId = apartmentId; this.startDate = startDate; this.endDate = endDate;
    }
    public Long getBookingId() { return bookingId; }
    public Long getApartmentId() { return apartmentId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
}
