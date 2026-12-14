package com.roamly.trip.internal;

import com.roamly.shared.web.Problems;
import com.roamly.trip.TripPlanning;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TripPlanningService implements TripPlanning {

    private final TripRepository trips;
    private final ActivityRepository activities;

    TripPlanningService(TripRepository trips, ActivityRepository activities) {
        this.trips = trips;
        this.activities = activities;
    }

    @Override
    @Transactional(readOnly = true)
    public TripFacts facts(UUID tripId, UUID userId) {
        Trip trip = owned(tripId, userId);
        return new TripFacts(
                trip.destinationSlug,
                trip.startDate,
                trip.endDate,
                trip.travelerCount,
                TripResponse.of(trip).budgetTotal(),
                List.copyOf(trip.interests));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanEntry> entries(UUID tripId, UUID userId) {
        owned(tripId, userId);
        return activities.findByTrip(tripId).stream()
                .map(a -> new PlanEntry(
                        a.id,
                        a.dayNumber,
                        a.startTime,
                        a.category.name(),
                        a.title,
                        a.note,
                        a.placeId,
                        a.durationMinutes,
                        a.generated))
                .toList();
    }

    @Override
    @Transactional
    public void replaceGenerated(UUID tripId, UUID userId, Collection<Integer> days, List<NewEntry> entries) {
        owned(tripId, userId);
        activities.deleteGenerated(tripId, days);
        activities.saveAll(entries.stream()
                .map(entry -> {
                    var activity = new Activity();
                    activity.tripId = tripId;
                    activity.generated = true;
                    apply(entry, activity);
                    return activity;
                })
                .toList());
    }

    @Override
    @Transactional
    public void update(UUID tripId, UUID userId, UUID entryId, NewEntry changed) {
        owned(tripId, userId);
        Activity activity = activities
                .findByIdAndTripId(entryId, tripId)
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Plan not found."));
        apply(changed, activity);
        activity.generated = false;
    }

    private static void apply(NewEntry entry, Activity activity) {
        activity.dayNumber = entry.dayNumber();
        activity.startTime = entry.startTime();
        activity.category = Expense.Category.valueOf(entry.category());
        activity.title = entry.title();
        activity.note = entry.note();
        activity.placeId = entry.placeId();
        activity.durationMinutes = entry.durationMinutes();
    }

    private Trip owned(UUID tripId, UUID userId) {
        return trips.findByIdAndUserId(tripId, userId)
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Trip not found."));
    }
}
