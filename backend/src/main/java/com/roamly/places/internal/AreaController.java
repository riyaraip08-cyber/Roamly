package com.roamly.places.internal;

import com.roamly.shared.web.Problems;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Everything found inside a destination's boundary, grouped by region. */
@RestController
@RequestMapping("/api/v1/areas")
class AreaController {

    private static final int PAGE_SIZE = 30;
    private static final String ATTRIBUTION = "© OpenStreetMap contributors, Open Database Licence (ODbL). "
            + "Community data: opening hours and fees have not been verified.";

    private final JdbcClient jdbc;
    private final AreaStore store;
    private final DiscoveryWorker worker;
    private final DiscoveryProperties properties;

    AreaController(JdbcClient jdbc, AreaStore store, DiscoveryWorker worker, DiscoveryProperties properties) {
        this.jdbc = jdbc;
        this.store = store;
        this.worker = worker;
        this.properties = properties;
    }

    /**
     * Returns what is stored for a destination at once, and starts a background fetch if it is missing or old. Calling
     * it again is how the page follows progress. Only listed destinations can be asked for, which bounds the traffic.
     */
    @PostMapping
    Area explore(@Valid @RequestBody ExploreRequest request) {
        long relation = store.relationOf(request.destination())
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "This destination cannot be explored yet."));
        String name = jdbc.sql("select name from destinations where slug = :slug")
                .param("slug", request.destination())
                .query(String.class)
                .single();
        AreaStore.Area area = store.findOrCreate(relation, name);
        if (needsFetch(area)) {
            store.retry(area.id());
            worker.queue(area.id());
            area = store.byId(area.id()).orElseThrow();
        }
        return view(area);
    }

    @GetMapping("/{id}/places")
    PlacePage places(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID region,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page) {
        if (page < 0 || page > 1000) {
            throw Problems.of(HttpStatus.BAD_REQUEST, "The page number is out of range.");
        }
        // A place on a boundary can be in two regions; it is listed once.
        String found = """
                select distinct on (p.id) p.*, r.name as region
                from areas r
                join area_places ap on ap.area_id = r.id
                join places p on p.id = ap.place_id
                where r.parent_id = :area
                """
                + (region == null ? "" : " and r.id = :region")
                + (category == null ? "" : " and p.category = :category")
                + " order by p.id, r.name";
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("area", id);
        if (region != null) {
            params.put("region", region);
        }
        if (category != null) {
            params.put("category", category);
        }
        long total = jdbc.sql("select count(*) from (" + found + ") x")
                .params(params)
                .query(Long.class)
                .single();
        List<FoundPlace> items = jdbc.sql(
                        "select * from (" + found + ") x order by score desc, name, id limit :limit offset :offset")
                .params(params)
                .param("limit", PAGE_SIZE)
                .param("offset", page * PAGE_SIZE)
                .query((row, number) -> map(row))
                .list();
        return new PlacePage(items, total, (long) (page + 1) * PAGE_SIZE < total);
    }

    private boolean needsFetch(AreaStore.Area area) {
        Instant now = Instant.now();
        boolean coolingDown = area.failedAt() != null
                && area.failedAt().plus(properties.retryFailedAfter()).isAfter(now);
        return switch (area.status()) {
            case PENDING, FETCHING -> true;
            case FAILED -> !coolingDown;
            case READY ->
                !coolingDown && area.fetchedAt().plus(properties.refreshAfter()).isBefore(now);
        };
    }

    private Area view(AreaStore.Area area) {
        Map<UUID, Region> regions = new LinkedHashMap<>();
        jdbc.sql("""
                        select r.id, r.name, p.category, count(p.id) as places
                        from areas r
                        left join area_places ap on ap.area_id = r.id
                        left join places p on p.id = ap.place_id
                        where r.parent_id = :area
                        group by r.id, r.name, p.category
                        order by r.osm_relation = :relation, r.name, r.id
                        """)
                .param("area", area.id())
                .param("relation", area.relation())
                .query(row -> {
                    Region region = regions.get(row.getObject("id", UUID.class));
                    if (region == null) {
                        region = new Region(
                                row.getObject("id", UUID.class), row.getString("name"), new LinkedHashMap<>());
                        regions.put(region.id(), region);
                    }
                    if (row.getString("category") != null) {
                        region.categories().put(row.getString("category"), row.getLong("places"));
                    }
                });
        return new Area(
                area.id(),
                area.name(),
                area.status(),
                area.fetchedAt() == null ? null : LocalDate.ofInstant(area.fetchedAt(), ZoneOffset.UTC),
                List.copyOf(regions.values()),
                ATTRIBUTION);
    }

    private static FoundPlace map(ResultSet row) throws SQLException {
        String id = row.getString("id");
        return new FoundPlace(
                id,
                row.getString("name"),
                row.getString("category"),
                row.getString("region"),
                row.getDouble("latitude"),
                row.getDouble("longitude"),
                row.getString("opening_hours"),
                row.getString("listed_fee"),
                row.getBoolean("free"),
                row.getString("cuisine"),
                row.getString("website"),
                // Stored IDs look like "osm:node/123".
                "https://www.openstreetmap.org/" + id.substring("osm:".length()),
                row.getObject("retrieved_on", LocalDate.class));
    }

    record ExploreRequest(@NotBlank String destination) {}

    record Area(
            UUID id,
            String name,
            AreaStore.Status status,
            LocalDate fetchedOn,
            List<Region> regions,
            String attribution) {}

    record Region(UUID id, String name, Map<String, Long> categories) {}

    record PlacePage(List<FoundPlace> items, long total, boolean more) {}

    record FoundPlace(
            String id,
            String name,
            String category,
            String region,
            double latitude,
            double longitude,
            String openingHours,
            String listedFee,
            boolean free,
            String cuisine,
            String website,
            String sourceUrl,
            LocalDate retrievedOn) {}
}
