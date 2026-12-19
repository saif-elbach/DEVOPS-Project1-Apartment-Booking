package com.unibz.bookings.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByApartmentIdOrderByStartDate(Long apartmentId);
    List<Booking> findByApartmentId(Long apartmentId);

    @Query("SELECT COUNT(b) > 0 FROM Booking b WHERE b.apartmentId = :apartmentId " +
           "AND b.startDate < :end AND b.endDate > :start AND (:excludeId IS NULL OR b.id <> :excludeId)")
    boolean overlaps(@Param("apartmentId") Long apartmentId, @Param("start") LocalDate start,
                     @Param("end") LocalDate end, @Param("excludeId") Long excludeId);
}
