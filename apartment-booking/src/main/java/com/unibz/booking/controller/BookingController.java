package com.unibz.booking.controller;

import com.unibz.booking.dto.BookingDto;
import com.unibz.booking.dto.BookingUpdateDto;
import com.unibz.booking.entity.Booking;
import com.unibz.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Bookings", description = "Guests reserve, reschedule and cancel stays")
@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) { this.service = service; }

    @Operation(summary = "Book an apartment for a date range (endDate exclusive)")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Invalid body or endDate not after startDate")
    @ApiResponse(responseCode = "404", description = "Apartment not found")
    @ApiResponse(responseCode = "409", description = "Dates overlap an existing booking")
    @PostMapping
    public ResponseEntity<Booking> create(@Valid @RequestBody BookingDto dto) {
        Booking saved = service.createBooking(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "List all bookings")
    @GetMapping
    public List<Booking> list() { return service.getAllBookings(); }

    @Operation(summary = "Get one booking")
    @ApiResponse(responseCode = "404", description = "Booking not found")
    @GetMapping("/{id}")
    public Booking get(@PathVariable Long id) { return service.getBookingById(id); }

    @Operation(summary = "Reschedule a booking")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "404", description = "Booking not found")
    @ApiResponse(responseCode = "409", description = "New dates overlap another booking")
    @PutMapping("/{id}")
    public Booking update(@PathVariable Long id, @Valid @RequestBody BookingUpdateDto dto) { return service.updateBooking(id, dto); }

    @Operation(summary = "Cancel a booking")
    @ApiResponse(responseCode = "204", description = "Cancelled")
    @ApiResponse(responseCode = "404", description = "Booking not found")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { service.cancelBooking(id); return ResponseEntity.noContent().build(); }
}
