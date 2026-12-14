package com.roamly.trip.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Callers must first check that the trip belongs to the signed-in user. */
interface ActivityRepository extends JpaRepository<Activity, UUID> {

    // Untimed entries follow the timed ones within their day.
    @Query("select a from Activity a where a.tripId = ?1 order by a.dayNumber, a.startTime nulls last, a.createdAt")
    List<Activity> findByTrip(UUID tripId);

    Optional<Activity> findByIdAndTripId(UUID id, UUID tripId);

    @Modifying
    @Query("delete from Activity a where a.tripId = ?1 and a.generated = true and a.dayNumber in ?2")
    void deleteGenerated(UUID tripId, Collection<Integer> days);

    long countByTripId(UUID tripId);
}
