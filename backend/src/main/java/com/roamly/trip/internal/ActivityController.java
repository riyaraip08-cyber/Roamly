package com.roamly.trip.internal;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.roamly.identity.RoamlyUser;
import com.roamly.shared.web.Problems;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trips/{tripId}/activities")
class ActivityController {

    private static final int MAX_ACTIVITIES = 300;

    private final TripRepository trips;
    private final ActivityRepository activities;

    ActivityController(TripRepository trips, ActivityRepository activities) {
        this.trips = trips;
        this.activities = activities;
    }

    @GetMapping
    List<Item> list(@AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId) {
        owned(user, tripId);
        return items(tripId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    List<Item> add(
            @AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId, @Valid @RequestBody NewActivity body) {
        Trip trip = owned(user, tripId);
        if (trip.startDate != null && body.dayNumber() > ChronoUnit.DAYS.between(trip.startDate, trip.endDate) + 1) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "That day is after the trip ends.");
        }
        if (activities.countByTripId(tripId) >= MAX_ACTIVITIES) {
            throw Problems.of(HttpStatus.CONFLICT, "This trip has reached the limit of " + MAX_ACTIVITIES + " plans.");
        }
        var activity = new Activity();
        activity.tripId = trip.id;
        activity.dayNumber = body.dayNumber();
        activity.startTime = body.startTime();
        activity.category = body.category();
        activity.title = body.title().strip();
        activity.note = body.note() == null || body.note().isBlank()
                ? null
                : body.note().strip();
        activities.saveAndFlush(activity);
        return items(tripId);
    }

    @DeleteMapping("/{activityId}")
    List<Item> remove(
            @AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId, @PathVariable UUID activityId) {
        owned(user, tripId);
        Activity activity = activities
                .findByIdAndTripId(activityId, tripId)
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Plan not found."));
        activities.delete(activity);
        return items(tripId);
    }

    private Trip owned(RoamlyUser user, UUID tripId) {
        return trips.findByIdAndUserId(tripId, user.id())
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Trip not found."));
    }

    private List<Item> items(UUID tripId) {
        return activities.findByTrip(tripId).stream()
                .map(a -> new Item(a.id, a.dayNumber, a.startTime, a.category, a.title, a.note))
                .toList();
    }

    record NewActivity(
            @NotNull @Min(1) @Max(31) Integer dayNumber,
            LocalTime startTime,
            @NotNull Expense.Category category,
            @NotBlank @Size(max = 100) String title,
            @Size(max = 300) String note) {}

    record Item(
            UUID id,
            int dayNumber,
            @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            Expense.Category category,
            String title,
            String note) {}
}
