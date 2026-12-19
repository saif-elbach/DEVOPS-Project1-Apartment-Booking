package com.unibz.apartments.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookedPeriodRepository extends JpaRepository<BookedPeriod, Long> {
    void deleteByApartmentId(Long apartmentId);
}
