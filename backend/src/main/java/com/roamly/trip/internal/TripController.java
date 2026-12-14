package com.roamly.trip.internal;

import com.roamly.identity.RoamlyUser;
import com.roamly.shared.web.Problems;
import jakarta.validation.Valid;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trips")
class TripController {

    static final int MAX_TRIPS = 50;
    private static final int MAX_NIGHTS = 30;

    private final TripRepository trips;

    TripController(TripRepository trips) {
        this.trips = trips;
    }

    @GetMapping
    List<TripResponse> list(@AuthenticationPrincipal RoamlyUser user) {
        return trips.findByUserIdOrderByCreatedAtDesc(user.id()).stream()
                .map(TripResponse::of)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TripResponse create(@AuthenticationPrincipal RoamlyUser user, @Valid @RequestBody TripRequest body) {
        if (trips.countByUserId(user.id()) >= MAX_TRIPS) {
            throw Problems.of(HttpStatus.CONFLICT, "You have reached the limit of " + MAX_TRIPS + " trips.");
        }
        var trip = new Trip();
        trip.userId = user.id();
        return save(trip, body);
    }

    @GetMapping("/{id}")
    TripResponse get(@AuthenticationPrincipal RoamlyUser user, @PathVariable UUID id) {
        return TripResponse.of(owned(user, id));
    }

    @PutMapping("/{id}")
    TripResponse update(
            @AuthenticationPrincipal RoamlyUser user, @PathVariable UUID id, @Valid @RequestBody TripRequest body) {
        Trip trip = owned(user, id);
        if (!Objects.equals(body.version(), trip.version)) {
            throw changedElsewhere();
        }
        return save(trip, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal RoamlyUser user, @PathVariable UUID id) {
        trips.delete(owned(user, id));
    }

    private Trip owned(RoamlyUser user, UUID id) {
        return trips.findByIdAndUserId(id, user.id())
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Trip not found."));
    }

    private TripResponse save(Trip trip, TripRequest body) {
        validate(body);
        trip.title = body.title().strip();
        trip.originText = body.origin().strip();
        trip.destinationSlug = body.destinationSlug();
        trip.startDate = body.startDate();
        trip.endDate = body.endDate();
        trip.travelerCount = body.travelerCount();
        trip.budgetAmount = body.budgetAmount();
        trip.budgetScope = body.budgetScope();
        trip.interests =
                body.interests() == null ? new ArrayList<>() : new ArrayList<>(new LinkedHashSet<>(body.interests()));
        trip.notes = body.notes() == null || body.notes().isBlank()
                ? null
                : body.notes().strip();
        try {
            return TripResponse.of(trips.saveAndFlush(trip));
        } catch (OptimisticLockingFailureException stale) {
            throw changedElsewhere();
        } catch (DataIntegrityViolationException violation) {
            // Bean validation covers the other constraints, leaving the destination reference.
            throw Problems.of(HttpStatus.BAD_REQUEST, "Choose a destination from the list.");
        }
    }

    private static void validate(TripRequest body) {
        var start = body.startDate();
        var end = body.endDate();
        if ((start == null) != (end == null)) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "Give both a start and an end date, or neither.");
        }
        if (start != null && (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) > MAX_NIGHTS)) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "The trip must end after it starts and last at most 30 nights.");
        }
        if ((body.budgetAmount() == null) != (body.budgetScope() == null)) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "Say whether the budget is per person or for everyone.");
        }
    }

    private static RuntimeException changedElsewhere() {
        return Problems.of(HttpStatus.CONFLICT, "This trip was changed elsewhere. Reload and try again.");
    }
}
