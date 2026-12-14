package com.roamly.trip.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every lookup is by owner, so another user's trip is indistinguishable from a missing one. */
interface TripRepository extends JpaRepository<Trip, UUID> {

    List<Trip> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<Trip> findByIdAndUserId(UUID id, UUID userId);

    long countByUserId(UUID userId);
}
