package com.unibz.apartments.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    @Query("SELECT a FROM Apartment a WHERE NOT EXISTS (SELECT p FROM BookedPeriod p " +
           "WHERE p.apartmentId = a.id AND p.startDate < :to AND p.endDate > :from) ORDER BY a.id")
    List<Apartment> findAvailable(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
