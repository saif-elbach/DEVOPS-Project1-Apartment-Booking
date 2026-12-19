package com.unibz.apartments.api;

import com.unibz.apartments.domain.Apartment;
import com.unibz.apartments.domain.ApartmentService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/apartments")
public class ApartmentController {
    public record ApartmentRequest(@NotBlank String name, @NotBlank String address) {}

    private final ApartmentService service;
    public ApartmentController(ApartmentService service) { this.service = service; }

    @Operation(summary = "List apartments; with from/to only those free for the whole range")
    @GetMapping
    public List<Apartment> list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return (from == null && to == null) ? service.all() : service.available(from, to);
    }

    @GetMapping("/{id}")
    public Apartment get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    public ResponseEntity<Apartment> create(@Valid @RequestBody ApartmentRequest r) {
        Apartment a = service.create(r.name(), r.address());
        return ResponseEntity.created(URI.create("/api/apartments/" + a.getId())).body(a);
    }

    @PutMapping("/{id}")
    public Apartment update(@PathVariable Long id, @Valid @RequestBody ApartmentRequest r) {
        return service.update(id, r.name(), r.address());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
}
