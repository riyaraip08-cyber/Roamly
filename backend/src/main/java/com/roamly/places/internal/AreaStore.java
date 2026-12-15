package com.roamly.places.internal;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Areas, their regions and the places found in them. */
@Component
class AreaStore {

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;

    AreaStore(JdbcClient jdbc, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    Optional<Long> relationOf(String destinationSlug) {
        return jdbc.sql("select osm_relation from destinations where slug = :slug and osm_relation is not null")
                .param("slug", destinationSlug)
                .query(Long.class)
                .optional();
    }

    Area findOrCreate(long relation, String name) {
        jdbc.sql("""
                        insert into areas (osm_relation, name, status) values (:relation, :name, 'PENDING')
                        on conflict (osm_relation) where parent_id is null do nothing
                        """).param("relation", relation).param("name", name).update();
        return jdbc.sql("select * from areas where osm_relation = :relation and parent_id is null")
                .param("relation", relation)
                .query((row, number) -> map(row))
                .single();
    }

    Optional<Area> byId(UUID id) {
        return jdbc.sql("select * from areas where id = :id")
                .param("id", id)
                .query((row, number) -> map(row))
                .optional();
    }

    List<UUID> unfinished() {
        return jdbc.sql("select id from areas where parent_id is null and status in ('PENDING', 'FETCHING')")
                .query(UUID.class)
                .list();
    }

    /** Regions already fetched recently, so a retry continues where the last attempt stopped. */
    Set<Long> regionsFetchedSince(UUID areaId, Instant since) {
        return jdbc.sql("select osm_relation from areas where parent_id = :id and fetched_at > :since")
                .param("id", areaId)
                .param("since", Timestamp.from(since))
                .query(Long.class)
                .set();
    }

    /** A refresh leaves a ready area ready, so its places stay visible while it runs. */
    void started(UUID id) {
        jdbc.sql("update areas set status = 'FETCHING' where id = :id and status <> 'READY'")
                .param("id", id)
                .update();
    }

    void retry(UUID id) {
        jdbc.sql("update areas set status = 'PENDING' where id = :id and status = 'FAILED'")
                .param("id", id)
                .update();
    }

    void failed(UUID id) {
        jdbc.sql("""
                        update areas set failed_at = :now,
                            status = case when status = 'READY' then 'READY' else 'FAILED' end
                        where id = :id
                        """)
                .param("now", Timestamp.from(Instant.now()))
                .param("id", id)
                .update();
    }

    /** Marks the area complete and forgets regions that no longer exist. */
    void finished(UUID id, List<Long> regionRelations) {
        transaction.executeWithoutResult(status -> {
            jdbc.sql("delete from areas where parent_id = :id and osm_relation not in (:relations)")
                    .param("id", id)
                    .param("relations", regionRelations)
                    .update();
            jdbc.sql("update areas set status = 'READY', fetched_at = :now, failed_at = null where id = :id")
                    .param("now", Timestamp.from(Instant.now()))
                    .param("id", id)
                    .update();
        });
    }

    /** Replaces what is known about one region in a single step. */
    void saveRegion(UUID areaId, long relation, String name, List<OsmPlaces.Found> places) {
        transaction.executeWithoutResult(status -> {
            UUID region = jdbc.sql("""
                            insert into areas (osm_relation, parent_id, name, status, fetched_at)
                            values (:relation, :parent, :name, 'READY', :now)
                            on conflict (parent_id, osm_relation) where parent_id is not null
                            do update set name = excluded.name, fetched_at = excluded.fetched_at
                            returning id
                            """)
                    .param("relation", relation)
                    .param("parent", areaId)
                    .param("name", name)
                    .param("now", Timestamp.from(Instant.now()))
                    .query(UUID.class)
                    .single();
            jdbc.sql("delete from area_places where area_id = :id")
                    .param("id", region)
                    .update();
            places.forEach(place -> {
                save(place);
                jdbc.sql("insert into area_places (area_id, place_id) values (:area, :place)")
                        .param("area", region)
                        .param("place", place.id())
                        .update();
            });
        });
    }

    /** A place already in the shipped snapshot keeps its destination, so trip planning is unaffected. */
    private void save(OsmPlaces.Found place) {
        jdbc.sql("""
                        insert into places (id, kind, category, name, latitude, longitude, opening_hours, listed_fee,
                                            free, cuisine, score, retrieved_on, website, wikidata, wikipedia)
                        values (:id, :kind, :category, :name, :latitude, :longitude, :openingHours, :listedFee,
                                :free, :cuisine, :score, current_date, :website, :wikidata, :wikipedia)
                        on conflict (id) do update set
                            kind = excluded.kind, category = excluded.category, name = excluded.name,
                            latitude = excluded.latitude, longitude = excluded.longitude,
                            opening_hours = excluded.opening_hours, listed_fee = excluded.listed_fee,
                            free = excluded.free, cuisine = excluded.cuisine, score = excluded.score,
                            retrieved_on = excluded.retrieved_on, website = excluded.website,
                            wikidata = excluded.wikidata, wikipedia = excluded.wikipedia
                        """)
                .param("id", place.id())
                .param("kind", place.kind().name())
                .param("category", place.category())
                .param("name", place.name())
                .param("latitude", place.latitude())
                .param("longitude", place.longitude())
                .param("openingHours", place.openingHours())
                .param("listedFee", place.listedFee())
                .param("free", place.free())
                .param("cuisine", place.cuisine())
                .param("score", place.score())
                .param("website", place.website())
                .param("wikidata", place.wikidata())
                .param("wikipedia", place.wikipedia())
                .update();
    }

    private static Area map(ResultSet row) throws SQLException {
        Timestamp fetched = row.getTimestamp("fetched_at");
        Timestamp failed = row.getTimestamp("failed_at");
        return new Area(
                row.getObject("id", UUID.class),
                row.getLong("osm_relation"),
                row.getString("name"),
                Status.valueOf(row.getString("status")),
                fetched == null ? null : fetched.toInstant(),
                failed == null ? null : failed.toInstant());
    }

    enum Status {
        PENDING,
        FETCHING,
        READY,
        FAILED
    }

    record Area(UUID id, long relation, String name, Status status, Instant fetchedAt, Instant failedAt) {}
}
