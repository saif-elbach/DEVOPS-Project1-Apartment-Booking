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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock BookingRepository bookingRepository;
    @Mock ApartmentRepository apartmentRepository;
    @InjectMocks BookingService service;

    private Apartment apt;
    private final LocalDate d1 = LocalDate.of(2027, 3, 1);
    private final LocalDate d5 = LocalDate.of(2027, 3, 5);

    @BeforeEach
    void setUp() {
        apt = new Apartment("Loft", "Via Roma 1");
        apt.setId(1L);
    }

    @Test
    void createsBookingWhenApartmentIsFree() {
        when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apt));
        when(bookingRepository.hasOverlappingBooking(1L, d1, d5, null)).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking b = service.createBooking(new BookingDto(1L, "Anna", d1, d5));

        assertThat(b.getApartmentId()).isEqualTo(1L);
        assertThat(b.getGuestName()).isEqualTo("Anna");
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void rejectsOverlappingBookingWithConflict() {
        when(apartmentRepository.findById(1L)).thenReturn(Optional.of(apt));
        when(bookingRepository.hasOverlappingBooking(1L, d1, d5, null)).thenReturn(true);

        assertThatThrownBy(() -> service.createBooking(new BookingDto(1L, "Anna", d1, d5)))
                .isInstanceOf(ConflictException.class);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsEndDateNotAfterStartDate() {
        assertThatThrownBy(() -> service.createBooking(new BookingDto(1L, "Anna", d5, d5)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("endDate must be after startDate");
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void rejectsBookingForUnknownApartment() {
        when(apartmentRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createBooking(new BookingDto(99L, "Anna", d1, d5)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rescheduleIgnoresTheBookingItselfWhenCheckingOverlap() {
        Booking existing = new Booking(apt, "Anna", d1, d5);
        existing.setId(7L);
        LocalDate d3 = d1.plusDays(2), d8 = d1.plusDays(7);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(bookingRepository.hasOverlappingBooking(1L, d3, d8, 7L)).thenReturn(false);
        when(bookingRepository.save(existing)).thenReturn(existing);

        Booking moved = service.updateBooking(7L, new BookingUpdateDto(d3, d8));

        assertThat(moved.getStartDate()).isEqualTo(d3);
        assertThat(moved.getEndDate()).isEqualTo(d8);
        verify(bookingRepository).hasOverlappingBooking(eq(1L), eq(d3), eq(d8), eq(7L));
    }

    @Test
    void rescheduleIntoAnotherBookingIsAConflict() {
        Booking existing = new Booking(apt, "Anna", d1, d5);
        existing.setId(7L);
        when(bookingRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(bookingRepository.hasOverlappingBooking(eq(1L), any(), any(), eq(7L))).thenReturn(true);

        assertThatThrownBy(() -> service.updateBooking(7L, new BookingUpdateDto(d1, d5.plusDays(1))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void cancellingUnknownBookingIsNotFound() {
        when(bookingRepository.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.cancelBooking(5L)).isInstanceOf(ResourceNotFoundException.class);
        verify(bookingRepository, never()).delete(any());
    }
}
