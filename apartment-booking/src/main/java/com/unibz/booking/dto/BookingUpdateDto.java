package com.unibz.booking.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Body for rescheduling a booking: PUT /api/bookings/{id}. */
public class BookingUpdateDto {
    @NotNull
    private LocalDate startDate;
    @NotNull
    private LocalDate endDate;

    public BookingUpdateDto() {}
    public BookingUpdateDto(LocalDate startDate, LocalDate endDate) { this.startDate = startDate; this.endDate = endDate; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
}
