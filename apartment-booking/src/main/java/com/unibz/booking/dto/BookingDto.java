package com.unibz.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** Body for creating a booking: POST /api/bookings. */
public class BookingDto {
    @NotNull
    private Long apartmentId;
    @NotBlank
    private String guestName;
    @NotNull
    private LocalDate startDate;
    @NotNull
    private LocalDate endDate;

    public BookingDto() {}
    public BookingDto(Long apartmentId, String guestName, LocalDate startDate, LocalDate endDate) {
        this.apartmentId = apartmentId; this.guestName = guestName; this.startDate = startDate; this.endDate = endDate;
    }
    public Long getApartmentId() { return apartmentId; }
    public void setApartmentId(Long apartmentId) { this.apartmentId = apartmentId; }
    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
}
