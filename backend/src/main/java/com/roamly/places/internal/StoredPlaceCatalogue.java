package com.roamly.places.internal;

import com.roamly.places.Place;
import com.roamly.places.PlaceCatalogue;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class StoredPlaceCatalogue implements PlaceCatalogue {

    private final JdbcClient jdbc;

    StoredPlaceCatalogue(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Place> forDestination(String slug) {
        return jdbc.sql("""
                        select p.* from places p join destinations d on d.slug = p.destination_slug
                        where d.slug = :slug or d.parent_slug = :slug
                        order by p.score desc, p.id
                        """)
                .param("slug", slug)
                .query((row, number) -> map(row))
                .list();
    }

    @Override
    public Map<String, Place> byIds(Collection<String> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return jdbc
                .sql("select * from places where id in (:ids)")
                .param("ids", ids)
                .query((row, number) -> map(row))
                .list()
                .stream()
                .collect(Collectors.toMap(Place::id, Function.identity()));
    }

    @Override
    public Optional<Point> centre(String destinationSlug) {
        return jdbc.sql("select latitude, longitude from destinations where slug = :slug and latitude is not null")
                .param("slug", destinationSlug)
                .query((row, number) -> new Point(row.getDouble("latitude"), row.getDouble("longitude")))
                .optional();
    }

    private static Place map(ResultSet row) throws SQLException {
        return new Place(
                row.getString("id"),
                Place.Kind.valueOf(row.getString("kind")),
                row.getString("category"),
                row.getString("name"),
                row.getDouble("latitude"),
                row.getDouble("longitude"),
                row.getString("opening_hours"),
                row.getString("listed_fee"),
                row.getBoolean("free"),
                row.getString("cuisine"),
                row.getInt("score"),
                row.getObject("retrieved_on", LocalDate.class));
    }
}
