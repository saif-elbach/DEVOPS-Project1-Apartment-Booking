package com.unibz.booking.service;

import com.unibz.booking.dto.ApartmentDto;
import com.unibz.booking.entity.Apartment;
import com.unibz.booking.exception.BadRequestException;
import com.unibz.booking.exception.ResourceNotFoundException;
import com.unibz.booking.repository.ApartmentRepository;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApartmentServiceTest {

    @Mock ApartmentRepository repo;
    @InjectMocks ApartmentService service;

    @Test
    void createTrimsInput() {
        when(repo.save(any(Apartment.class))).thenAnswer(i -> i.getArgument(0));
        Apartment a = service.createApartment(new ApartmentDto("  Loft ", " Via Roma 1 "));
        assertThat(a.getName()).isEqualTo("Loft");
        assertThat(a.getAddress()).isEqualTo("Via Roma 1");
    }

    @Test
    void unknownApartmentIsNotFound() {
        when(repo.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getApartmentById(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void searchRejectsEmptyOrInvertedRange() {
        LocalDate d = LocalDate.of(2027, 1, 10);
        assertThatThrownBy(() -> service.searchAvailableApartments(d, d)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.searchAvailableApartments(d, d.minusDays(1))).isInstanceOf(BadRequestException.class);
        verifyNoInteractions(repo);
    }
}
