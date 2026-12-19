package com.unibz.bookings.api;

import com.unibz.bookings.domain.Booking;
import com.unibz.bookings.domain.BookingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    public record CreateBooking(@NotNull Long apartmentId, @NotBlank String guestName,
                                @NotNull LocalDate startDate, @NotNull LocalDate endDate) {}
    public record Reschedule(@NotNull LocalDate startDate, @NotNull LocalDate endDate) {}

    private final BookingService service;
    public BookingController(BookingService service) { this.service = service; }

    @GetMapping
    public List<Booking> list(@RequestParam(required = false) Long apartmentId) { return service.all(apartmentId); }

    @GetMapping("/{id}")
    public Booking get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    public ResponseEntity<Booking> create(@Valid @RequestBody CreateBooking r) {
        Booking b = service.create(r.apartmentId(), r.guestName(), r.startDate(), r.endDate());
        return ResponseEntity.created(URI.create("/api/bookings/" + b.getId())).body(b);
    }

    @PutMapping("/{id}")
    public Booking reschedule(@PathVariable Long id, @Valid @RequestBody Reschedule r) {
        return service.reschedule(id, r.startDate(), r.endDate());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable Long id) { service.cancel(id); return ResponseEntity.noContent().build(); }
}
