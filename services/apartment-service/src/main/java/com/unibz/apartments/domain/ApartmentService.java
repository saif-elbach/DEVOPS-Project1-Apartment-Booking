package com.unibz.apartments.domain;

import com.unibz.apartments.api.ApiException;
import com.unibz.apartments.messaging.EventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ApartmentService {
    private final ApartmentRepository apartments;
    private final BookedPeriodRepository periods;
    private final EventPublisher events;

    public ApartmentService(ApartmentRepository apartments, BookedPeriodRepository periods, EventPublisher events) {
        this.apartments = apartments; this.periods = periods; this.events = events;
    }

    public List<Apartment> all() { return apartments.findAll(); }

    public Apartment get(Long id) {
        return apartments.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Apartment not found: " + id));
    }

    @Transactional
    public Apartment create(String name, String address) { return apartments.save(new Apartment(name.trim(), address.trim())); }

    @Transactional
    public Apartment update(Long id, String name, String address) {
        Apartment a = get(id);
        a.setName(name.trim());
        a.setAddress(address.trim());
        return apartments.save(a);
    }

    /** Deleting an apartment is announced so booking-service can drop the apartment's bookings. */
    @Transactional
    public void delete(Long id) {
        apartments.delete(get(id));
        periods.deleteByApartmentId(id);
        events.apartmentDeleted(id);
    }

    public List<Apartment> available(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new ApiException(HttpStatus.BAD_REQUEST, "'from' and 'to' are required");
        if (!to.isAfter(from)) throw new ApiException(HttpStatus.BAD_REQUEST, "'to' date must be after 'from' date");
        return apartments.findAvailable(from, to);
    }
}
