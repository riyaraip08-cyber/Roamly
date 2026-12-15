package com.roamly.places.internal;

import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Fetches areas one at a time in the background, because the public servers are shared and often slow. An area is
 * fetched sub-region by sub-region, so a large one is covered evenly instead of being cut off at a single limit.
 */
@Component
@EnableConfigurationProperties(DiscoveryProperties.class)
class DiscoveryWorker {

    private static final Logger LOG = LoggerFactory.getLogger(DiscoveryWorker.class);
    private static final int PER_CATEGORY = 100;
    // Overpass numbers the area of a relation this far above the relation's own ID.
    private static final long AREA_OFFSET = 3_600_000_000L;

    private final OverpassClient overpass;
    private final AreaStore store;
    private final DiscoveryProperties properties;
    private final Set<UUID> queued = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("discovery").daemon().factory());

    DiscoveryWorker(OverpassClient overpass, AreaStore store, DiscoveryProperties properties) {
        this.overpass = overpass;
        this.store = store;
        this.properties = properties;
    }

    void queue(UUID areaId) {
        if (queued.add(areaId)) {
            executor.execute(() -> fetch(areaId));
        }
    }

    /** Picks up work that a restart interrupted. */
    @EventListener(ApplicationReadyEvent.class)
    void resume() {
        store.unfinished().forEach(this::queue);
    }

    @PreDestroy
    void stop() {
        executor.shutdownNow();
    }

    private void fetch(UUID areaId) {
        try {
            AreaStore.Area area = store.byId(areaId).orElseThrow();
            store.started(areaId);
            List<Region> regions = regionsOf(area);
            Set<Long> done = store.regionsFetchedSince(areaId, Instant.now().minus(properties.refreshAfter()));
            List<Long> kept = new ArrayList<>();
            for (Region region : regions) {
                kept.add(region.relation());
                if (!done.contains(region.relation())) {
                    save(area, region, placesQuery(region.relation()));
                }
            }
            if (hasSubRegions(area, regions)) {
                Region rest = new Region(area.relation(), "Elsewhere in " + area.name());
                if (done.contains(rest.relation()) || save(area, rest, leftoverQuery(area.relation(), regions))) {
                    kept.add(rest.relation());
                }
            }
            store.finished(areaId, kept);
            LOG.info("Fetched {} in {} regions", area.name(), regions.size());
        } catch (InterruptedException exception) {
            // Shutting down. The area stays unfinished and is resumed at the next start.
            Thread.currentThread().interrupt();
        } catch (RuntimeException exception) {
            LOG.warn("Could not fetch area {}", areaId, exception);
            store.failed(areaId);
        } finally {
            queued.remove(areaId);
        }
    }

    /** Stores a region's places. The catch-all region is only kept when it has something in it. */
    private boolean save(AreaStore.Area area, Region region, String query) throws InterruptedException {
        Thread.sleep(properties.pause());
        var places = OsmPlaces.from(overpass.query(query), area.name(), PER_CATEGORY);
        boolean rest = region.relation() == area.relation();
        if (places.isEmpty() && rest && !region.name().equals(area.name())) {
            return false;
        }
        store.saveRegion(area.id(), region.relation(), region.name(), places);
        return true;
    }

    private static boolean hasSubRegions(AreaStore.Area area, List<Region> regions) {
        return regions.stream().anyMatch(region -> region.relation() != area.relation());
    }

    /** The administrative level just below the area's own, or the area itself if it has none. */
    private List<Region> regionsOf(AreaStore.Area area) throws InterruptedException {
        var relations = overpass.query("""
                [out:json][timeout:90];
                rel(%d);out tags;
                area(%d)->.a;
                rel(area.a)["boundary"="administrative"]["admin_level"~"^[3-6]$"];out tags;
                """.formatted(area.relation(), AREA_OFFSET + area.relation()));
        int own = relations.stream()
                .filter(element -> element.id() == area.relation())
                .map(DiscoveryWorker::level)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The boundary was not found."));
        Integer below = relations.stream()
                .map(DiscoveryWorker::level)
                .filter(level -> level != null && level > own)
                .min(Comparator.naturalOrder())
                .orElse(null);
        if (below == null) {
            return List.of(new Region(area.relation(), area.name()));
        }
        return relations.stream()
                .filter(element -> below.equals(level(element)))
                .map(element -> new Region(
                        element.id(),
                        element.tags().getOrDefault("name:en", element.tags().get("name"))))
                .filter(region -> region.name() != null)
                .distinct()
                .toList();
    }

    private static Integer level(OverpassClient.Element element) {
        String level = element.tags() == null ? null : element.tags().get("admin_level");
        return level != null && level.matches("\\d{1,2}") ? Integer.valueOf(level) : null;
    }

    private static String placesQuery(long relation) {
        String area = "area.a";
        return """
                [out:json][timeout:120];
                area(%d)->.a;
                (%s);out center tags;
                (%s);out center tags;
                """.formatted(AREA_OFFSET + relation, sights(area), food(area));
    }

    /** What lies inside the boundary but in none of its sub-regions, so gaps between them lose nothing. */
    private static String leftoverQuery(long relation, List<Region> regions) {
        String covered = regions.stream()
                .map(region -> "area(%d);".formatted(AREA_OFFSET + region.relation()))
                .collect(Collectors.joining());
        return """
                [out:json][timeout:150];
                area(%d)->.a;
                (%s%s)->.all;
                (%s)->.covered;
                nwr.all(area.covered)->.in;
                (.all; - .in;);out center tags;
                """.formatted(AREA_OFFSET + relation, sights("area.a"), food("area.a"), covered);
    }

    private static String sights(String area) {
        return """
                nwr(AREA)["name"]["tourism"~"^(attraction|viewpoint|museum|gallery|zoo|theme_park)$"];
                nwr(AREA)["name"]["historic"];
                nwr(AREA)["name"]["waterway"="waterfall"];
                nwr(AREA)["name"]["natural"~"^(beach|cave_entrance)$"];
                nwr(AREA)["name"]["amenity"="place_of_worship"]["wikidata"];
                nwr(AREA)["name"]["leisure"~"^(park|nature_reserve|garden)$"]["wikidata"];
                """.replace("AREA", area);
    }

    private static String food(String area) {
        return "nwr(%s)[\"name\"][\"amenity\"~\"^(restaurant|cafe)$\"][\"cuisine\"];".formatted(area);
    }

    private record Region(long relation, String name) {}
}
