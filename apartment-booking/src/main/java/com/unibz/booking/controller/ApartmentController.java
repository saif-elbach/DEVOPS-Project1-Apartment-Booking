package com.unibz.booking.controller;

import com.unibz.booking.dto.ApartmentDto;
import com.unibz.booking.entity.Apartment;
import com.unibz.booking.entity.Booking;
import com.unibz.booking.service.ApartmentService;
import com.unibz.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Apartments", description = "Hosts manage apartment listings; guests search availability")
@RestController
@RequestMapping("/api/apartments")
public class ApartmentController {
    private final ApartmentService service;
    private final BookingService bookingService;

    public ApartmentController(ApartmentService service, BookingService bookingService) {
        this.service = service;
        this.bookingService = bookingService;
    }

    @Operation(summary = "Create an apartment")
    @ApiResponse(responseCode = "201", description = "Created; Location header points to the new apartment")
    @ApiResponse(responseCode = "400", description = "name or address missing")
    @PostMapping
    public ResponseEntity<Apartment> create(@Valid @RequestBody ApartmentDto dto) {
        Apartment saved = service.createApartment(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @Operation(summary = "List apartments; with from/to only those free for the whole range")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "to is not after from")
    @GetMapping
    public List<Apartment> list(
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from == null && to == null) return service.getAllApartments();
        return service.searchAvailableApartments(from, to);
    }

    @Operation(summary = "Get one apartment")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "404", description = "Apartment not found")
    @GetMapping("/{id}")
    public Apartment get(@PathVariable Long id) { return service.getApartmentById(id); }

    @Operation(summary = "Replace an apartment's name and address")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "404", description = "Apartment not found")
    @PutMapping("/{id}")
    public Apartment update(@PathVariable Long id, @Valid @RequestBody ApartmentDto dto) { return service.updateApartment(id, dto); }

    @Operation(summary = "Delete an apartment and its bookings")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "Apartment not found")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { service.deleteApartment(id); return ResponseEntity.noContent().build(); }

    @Operation(summary = "List the bookings of an apartment (its calendar)")
    @GetMapping("/{id}/bookings")
    public List<Booking> bookings(@PathVariable Long id) { return bookingService.getBookingsForApartment(id); }

    @Operation(summary = "Deprecated alias of GET /api/apartments?from=&to=", deprecated = true)
    @GetMapping("/search")
    public List<Apartment> search(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.searchAvailableApartments(from, to);
    }
}
