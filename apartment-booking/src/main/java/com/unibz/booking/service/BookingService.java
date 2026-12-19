package com.unibz.booking.service;

import com.unibz.booking.dto.BookingDto;
import com.unibz.booking.dto.BookingUpdateDto;
import com.unibz.booking.entity.Apartment;
import com.unibz.booking.entity.Booking;
import com.unibz.booking.exception.BadRequestException;
import com.unibz.booking.exception.ConflictException;
import com.unibz.booking.exception.ResourceNotFoundException;
import com.unibz.booking.repository.ApartmentRepository;
import com.unibz.booking.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Booking rules:
 *  1. endDate must be strictly after startDate (checkout day is exclusive)
 *  2. the apartment must exist
 *  3. two bookings of the same apartment must never overlap
 */
@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final ApartmentRepository apartmentRepository;

    public BookingService(BookingRepository bookingRepository, ApartmentRepository apartmentRepository) {
        this.bookingRepository = bookingRepository;
        this.apartmentRepository = apartmentRepository;
    }

    public List<Booking> getAllBookings() { return bookingRepository.findAll(); }

    public List<Booking> getBookingsForApartment(Long apartmentId) {
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ResourceNotFoundException("Apartment not found: " + apartmentId);
        }
        return bookingRepository.findByApartment_IdOrderByStartDate(apartmentId);
    }

    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    static void validateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) throw new BadRequestException("startDate and endDate are required");
        if (!end.isAfter(start)) throw new BadRequestException("endDate must be after startDate");
    }

    @Transactional
    public Booking createBooking(BookingDto dto) {
        validateRange(dto.getStartDate(), dto.getEndDate());
        Apartment apt = apartmentRepository.findById(dto.getApartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found: " + dto.getApartmentId()));
        if (bookingRepository.hasOverlappingBooking(apt.getId(), dto.getStartDate(), dto.getEndDate(), null)) {
            throw new ConflictException("Apartment is already booked for the specified dates");
        }
        return bookingRepository.save(new Booking(apt, dto.getGuestName(), dto.getStartDate(), dto.getEndDate()));
    }

    @Transactional
    public Booking updateBooking(Long id, BookingUpdateDto dto) {
        Booking b = getBookingById(id);
        validateRange(dto.getStartDate(), dto.getEndDate());
        if (bookingRepository.hasOverlappingBooking(b.getApartment().getId(), dto.getStartDate(), dto.getEndDate(), b.getId())) {
            throw new ConflictException("New dates conflict with an existing booking");
        }
        b.setStartDate(dto.getStartDate());
        b.setEndDate(dto.getEndDate());
        return bookingRepository.save(b);
    }

    @Transactional
    public void cancelBooking(Long id) { bookingRepository.delete(getBookingById(id)); }
}
