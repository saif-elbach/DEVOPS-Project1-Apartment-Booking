package com.unibz.bookings.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface KnownApartmentRepository extends JpaRepository<KnownApartment, Long> {

    /** Insert the cache row unless another request already did (no duplicate-key error under concurrency). */
    @Modifying
    @Query(value = "INSERT INTO known_apartments (id, name) VALUES (:id, :name) ON CONFLICT (id) DO NOTHING", nativeQuery = true)
    void insertIfAbsent(@Param("id") Long id, @Param("name") String name);

    /**
     * SELECT ... FOR UPDATE on the apartment's row: bookings of the same apartment are serialised,
     * so two concurrent requests cannot both pass the overlap check.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT k FROM KnownApartment k WHERE k.id = :id")
    Optional<KnownApartment> lockById(@Param("id") Long id);
}
