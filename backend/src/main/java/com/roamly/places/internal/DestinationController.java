package com.roamly.places.internal;

import com.roamly.shared.web.Problems;
import java.math.BigDecimal;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The curated destination catalogue. Descriptions always travel with their source and licence. */
@RestController
@RequestMapping("/api/v1/destinations")
class DestinationController {

    private final JdbcClient jdbc;

    DestinationController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Top-level destinations only; their bases are returned with the detail. */
    @GetMapping
    List<Destination> list() {
        return jdbc.sql("select * from destinations where parent_slug is null order by name")
                .query((row, number) -> map(row))
                .list();
    }

    @GetMapping("/{slug}")
    Detail get(@PathVariable String slug) {
        Destination destination = jdbc.sql("select * from destinations where slug = :slug")
                .param("slug", slug)
                .query((row, number) -> map(row))
                .optional()
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Destination not found."));
        List<Destination> bases = jdbc.sql("select * from destinations where parent_slug = :slug order by name")
                .param("slug", slug)
                .query((row, number) -> map(row))
                .list();
        return new Detail(destination, bases);
    }

    private static Destination map(ResultSet row) throws SQLException {
        Array tags = row.getArray("tags");
        String summary = row.getString("summary");
        return new Destination(
                row.getString("slug"),
                row.getString("name"),
                row.getString("state"),
                row.getObject("osm_relation") != null,
                List.of((String[]) tags.getArray()),
                row.getObject("latitude", BigDecimal.class),
                row.getObject("longitude", BigDecimal.class),
                summary,
                summary == null
                        ? null
                        : new Source(
                                row.getString("source_name"),
                                row.getString("source_url"),
                                row.getString("licence"),
                                row.getObject("retrieved_on", LocalDate.class),
                                row.getString("confidence")));
    }

    record Detail(Destination destination, List<Destination> bases) {}

    record Destination(
            String slug,
            String name,
            String state,
            boolean explorable,
            List<String> tags,
            BigDecimal latitude,
            BigDecimal longitude,
            String summary,
            Source source) {}

    record Source(String name, String url, String licence, LocalDate retrievedOn, String confidence) {}
}
