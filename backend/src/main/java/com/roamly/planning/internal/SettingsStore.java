package com.roamly.planning.internal;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Callers must first check that the trip belongs to the signed-in user. */
@Component
class SettingsStore {

    private final JdbcClient jdbc;

    SettingsStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Settings find(UUID tripId) {
        return jdbc.sql("select * from plan_settings where trip_id = :trip")
                .param("trip", tripId)
                .query((row, number) -> new Settings(
                        Settings.Pace.valueOf(row.getString("pace")),
                        Settings.Transport.valueOf(row.getString("transport")),
                        Settings.StayType.valueOf(row.getString("stay_type")),
                        row.getBigDecimal("stay_rate"),
                        row.getBigDecimal("food_rate"),
                        row.getBigDecimal("transport_rate")))
                .optional()
                .orElse(Settings.DEFAULTS);
    }

    void save(UUID tripId, Settings settings) {
        jdbc.sql("""
                        insert into plan_settings
                            (trip_id, pace, transport, stay_type, stay_rate, food_rate, transport_rate)
                        values (:trip, :pace, :transport, :stayType, :stayRate, :foodRate, :transportRate)
                        on conflict (trip_id) do update set
                            pace = excluded.pace, transport = excluded.transport, stay_type = excluded.stay_type,
                            stay_rate = excluded.stay_rate, food_rate = excluded.food_rate,
                            transport_rate = excluded.transport_rate
                        """)
                .param("trip", tripId)
                .param("pace", settings.pace().name())
                .param("transport", settings.transport().name())
                .param("stayType", settings.stayType().name())
                .param("stayRate", settings.stayRate())
                .param("foodRate", settings.foodRate())
                .param("transportRate", settings.transportRate())
                .update();
    }
}
