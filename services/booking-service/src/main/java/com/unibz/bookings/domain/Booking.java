package com.unibz.bookings.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private Long apartmentId;
    @Column(nullable = false) private String guestName;
    @Column(nullable = false) private LocalDate startDate;
    @Column(nullable = false) private LocalDate endDate;

    public Booking() {}
    public Booking(Long apartmentId, String guestName, LocalDate startDate, LocalDate endDate) {
        this.apartmentId = apartmentId; this.guestName = guestName; this.startDate = startDate; this.endDate = endDate;
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getApartmentId() { return apartmentId; }
    public String getGuestName() { return guestName; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate d) { this.startDate = d; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate d) { this.endDate = d; }
}
