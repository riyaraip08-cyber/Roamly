package com.roamly.planning.internal;

import com.roamly.identity.RoamlyUser;
import com.roamly.places.Place;
import com.roamly.places.PlaceCatalogue;
import com.roamly.shared.web.Problems;
import com.roamly.trip.TripPlanning;
import com.roamly.trip.TripPlanning.NewEntry;
import com.roamly.trip.TripPlanning.PlanEntry;
import com.roamly.trip.TripPlanning.TripFacts;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trips/{tripId}/itinerary")
class ItineraryController {

    private static final int ALTERNATIVES = 8;

    private final TripPlanning trips;
    private final PlaceCatalogue catalogue;
    private final SettingsStore settingsStore;
    private final ItineraryEngine engine = new ItineraryEngine();

    ItineraryController(TripPlanning trips, PlaceCatalogue catalogue, SettingsStore settingsStore) {
        this.trips = trips;
        this.catalogue = catalogue;
        this.settingsStore = settingsStore;
    }

    @GetMapping
    ItineraryResponse get(@AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId) {
        return respond(user, tripId, List.of());
    }

    @PostMapping("/generate")
    ItineraryResponse generate(
            @AuthenticationPrincipal RoamlyUser user,
            @PathVariable UUID tripId,
            @Valid @RequestBody Settings settings) {
        TripFacts trip = trips.facts(tripId, user.id());
        int days = requireDays(trip);
        var warnings = build(
                user,
                tripId,
                trip,
                settings,
                IntStream.rangeClosed(1, days).boxed().toList(),
                Set.of());
        settingsStore.save(tripId, settings);
        return respond(user, tripId, warnings);
    }

    /** Plans one day again with places not used elsewhere, leaving every other day as it is. */
    @PostMapping("/days/{day}/regenerate")
    ItineraryResponse regenerate(
            @AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId, @PathVariable int day) {
        TripFacts trip = trips.facts(tripId, user.id());
        if (day < 1 || day > requireDays(trip)) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "That day is not part of the trip.");
        }
        var previous = trips.entries(tripId, user.id()).stream()
                .filter(entry -> entry.dayNumber() == day && entry.placeId() != null)
                .map(PlanEntry::placeId)
                .collect(Collectors.toSet());
        var warnings = build(user, tripId, trip, settingsStore.find(tripId), List.of(day), previous);
        return respond(user, tripId, warnings);
    }

    /** Unused places of the same kind, nearest first. */
    @GetMapping("/entries/{entryId}/alternatives")
    List<ItineraryResponse.Spot> alternatives(
            @AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId, @PathVariable UUID entryId) {
        TripFacts trip = trips.facts(tripId, user.id());
        var entries = trips.entries(tripId, user.id());
        PlanEntry entry = find(entries, entryId);
        var used = entries.stream()
                .map(PlanEntry::placeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        var places = catalogue.forDestination(trip.destinationSlug());
        Place.Kind kind = entry.category().equals("FOOD") ? Place.Kind.FOOD : Place.Kind.SIGHT;
        // Distances are measured from this stop, or from the closest other stop that day if it has no place.
        var byId = places.stream().collect(Collectors.toMap(Place::id, place -> place));
        int at = entries.indexOf(entry);
        Place near = entries.stream()
                .filter(other -> other.dayNumber() == entry.dayNumber() && byId.containsKey(other.placeId()))
                .min(Comparator.comparingInt(other -> Math.abs(entries.indexOf(other) - at)))
                .map(other -> byId.get(other.placeId()))
                .orElse(null);
        Comparator<Place> order = near == null
                ? Comparator.comparingInt(place -> -place.score())
                : Comparator.comparingDouble(place -> Geo.km(near, place));
        return places.stream()
                .filter(place -> place.kind() == kind && !used.contains(place.id()))
                .sorted(order)
                .limit(ALTERNATIVES)
                .map(ItineraryResponse.Spot::of)
                .toList();
    }

    /** Edits a stop, or swaps its place when a place ID is given. */
    @PutMapping("/entries/{entryId}")
    ItineraryResponse edit(
            @AuthenticationPrincipal RoamlyUser user,
            @PathVariable UUID tripId,
            @PathVariable UUID entryId,
            @Valid @RequestBody Edit edit) {
        TripFacts trip = trips.facts(tripId, user.id());
        PlanEntry entry = find(trips.entries(tripId, user.id()), entryId);
        String title = edit.title().strip();
        String placeId = entry.placeId();
        Integer duration = entry.durationMinutes();
        String note = entry.note();
        if (edit.placeId() != null) {
            Place place = catalogue.forDestination(trip.destinationSlug()).stream()
                    .filter(candidate -> candidate.id().equals(edit.placeId()))
                    .findFirst()
                    .orElseThrow(() -> Problems.of(HttpStatus.BAD_REQUEST, "Choose a place from the list."));
            placeId = place.id();
            title = place.kind() == Place.Kind.FOOD ? mealTitle(entry.title(), place.name()) : place.name();
            // The old note described the old place.
            note = null;
            if (place.kind() == Place.Kind.SIGHT) {
                duration = ItineraryEngine.visitMinutes(place.category());
            }
        }
        trips.update(
                tripId,
                user.id(),
                entryId,
                new NewEntry(entry.dayNumber(), edit.startTime(), entry.category(), title, note, placeId, duration));
        return respond(user, tripId, List.of());
    }

    private static String mealTitle(String previous, String place) {
        for (String meal : List.of("Lunch", "Dinner")) {
            if (previous.startsWith(meal)) {
                return meal + " at " + place;
            }
        }
        return place;
    }

    record Edit(
            @NotBlank @Size(max = 100) String title,
            LocalTime startTime,
            @Size(max = 60) String placeId) {}

    private List<String> build(
            RoamlyUser user, UUID tripId, TripFacts trip, Settings settings, List<Integer> days, Set<String> avoid) {
        var places = catalogue.forDestination(trip.destinationSlug());
        var centre = catalogue.centre(trip.destinationSlug());
        if (centre.isEmpty() || places.stream().noneMatch(place -> place.kind() == Place.Kind.SIGHT)) {
            throw Problems.of(
                    HttpStatus.CONFLICT, "There is not enough place data for this destination to plan automatically.");
        }
        var entries = trips.entries(tripId, user.id());
        // Keep clear of what stays: the user's own entries, and generated days not being replaced.
        var kept = entries.stream()
                .filter(entry -> !entry.generated() || !days.contains(entry.dayNumber()))
                .toList();
        var excluded = new HashSet<>(avoid);
        kept.stream().map(PlanEntry::placeId).filter(Objects::nonNull).forEach(excluded::add);
        var busy = new ArrayList<ItineraryEngine.Busy>();
        for (PlanEntry entry : kept) {
            if (entry.startTime() != null) {
                int from = entry.startTime().toSecondOfDay() / 60;
                int length = entry.durationMinutes() == null ? 60 : entry.durationMinutes();
                busy.add(new ItineraryEngine.Busy(entry.dayNumber(), from, from + length));
            }
        }
        var result = engine.plan(new ItineraryEngine.Request(
                days, requireDays(trip), settings, trip.interests(), centre.get(), places, excluded, busy));
        trips.replaceGenerated(tripId, user.id(), days, result.entries());
        return result.warnings();
    }

    private ItineraryResponse respond(RoamlyUser user, UUID tripId, List<String> warnings) {
        TripFacts trip = trips.facts(tripId, user.id());
        var entries = trips.entries(tripId, user.id());
        var places = catalogue.byIds(entries.stream()
                .map(PlanEntry::placeId)
                .filter(Objects::nonNull)
                .toList());
        return ItineraryResponse.of(trip, settingsStore.find(tripId), entries, places, warnings);
    }

    private static int requireDays(TripFacts trip) {
        return trip.days()
                .orElseThrow(() -> Problems.of(HttpStatus.BAD_REQUEST, "Add start and end dates to the trip first."));
    }

    private static PlanEntry find(List<PlanEntry> entries, UUID id) {
        return entries.stream()
                .filter(entry -> entry.id().equals(id))
                .findFirst()
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Plan not found."));
    }
}
