package com.unibz.bookings;

import com.unibz.bookings.api.ApiException;
import com.unibz.bookings.client.ApartmentClient;
import com.unibz.bookings.domain.*;
import com.unibz.bookings.messaging.EventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    @Mock BookingRepository bookings;
    @Mock KnownApartmentRepository known;
    @Mock ApartmentClient apartments;
    @Mock EventPublisher events;
    @InjectMocks BookingService service;

    final LocalDate d1 = LocalDate.of(2027, 5, 1), d4 = LocalDate.of(2027, 5, 4);

    @Test
    void cachedApartmentNeedsNoRemoteCallAndEventIsPublished() {
        when(known.existsById(1L)).thenReturn(true);
        when(bookings.overlaps(1L, d1, d4, null)).thenReturn(false);
        when(bookings.save(any())).thenAnswer(i -> { Booking b = i.getArgument(0); b.setId(10L); return b; });

        Booking b = service.create(1L, " Anna ", d1, d4);

        assertThat(b.getGuestName()).isEqualTo("Anna");
        verifyNoInteractions(apartments);
        verify(events).publish("CREATED", b);
    }

    @Test
    void unknownApartmentIsLookedUpOnceAndCached() {
        when(known.existsById(2L)).thenReturn(false);
        when(apartments.find(2L)).thenReturn(Optional.of(new ApartmentClient.ApartmentDto(2L, "Loft", "Via Roma")));
        when(bookings.save(any())).thenAnswer(i -> i.getArgument(0));

        service.create(2L, "Ben", d1, d4);

        verify(known).save(argThat(k -> k.getId() == 2L && k.getName().equals("Loft")));
    }

    @Test
    void apartmentMissingInApartmentServiceIs404() {
        when(known.existsById(3L)).thenReturn(false);
        when(apartments.find(3L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(3L, "Ben", d1, d4))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(events, never()).publish(any(), any());
    }

    @Test
    void overlapIs409() {
        when(known.existsById(1L)).thenReturn(true);
        when(bookings.overlaps(1L, d1, d4, null)).thenReturn(true);
        assertThatThrownBy(() -> service.create(1L, "Ben", d1, d4))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void invertedDatesAre400() {
        assertThatThrownBy(() -> service.create(1L, "Ben", d4, d1))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(bookings, apartments, events);
    }

    @Test
    void deletingAnApartmentCancelsItsBookings() {
        Booking b = new Booking(5L, "Cleo", d1, d4); b.setId(20L);
        when(bookings.findByApartmentId(5L)).thenReturn(List.of(b));

        service.apartmentDeleted(5L);

        verify(bookings).delete(b);
        verify(events).publish("CANCELLED", b);
        verify(known).deleteById(5L);
    }
}
