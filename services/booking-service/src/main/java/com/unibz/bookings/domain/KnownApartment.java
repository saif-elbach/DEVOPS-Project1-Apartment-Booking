package com.unibz.bookings.domain;

import jakarta.persistence.*;

/** Cache of apartments this service has already validated against apartment-service. */
@Entity
@Table(name = "known_apartments")
public class KnownApartment {
    @Id private Long id;
    @Column(nullable = false) private String name;

    public KnownApartment() {}
    public KnownApartment(Long id, String name) { this.id = id; this.name = name; }
    public Long getId() { return id; }
    public String getName() { return name; }
}
