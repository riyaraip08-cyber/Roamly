-- Discovery covers a destination by its OpenStreetMap boundary, one sub-region at a time.
-- The relation IDs were looked up in OpenStreetMap on 2026-12-14.
alter table destinations add column osm_relation bigint;
update destinations set osm_relation = 11251493 where slug = 'goa';
update destinations set osm_relation = 2027521 where slug = 'meghalaya';
update destinations set osm_relation = 2020511 where slug = 'coorg';
update destinations set osm_relation = 2018203 where slug = 'wayanad';

-- Discovered places belong to areas; only the shipped snapshot has a destination.
alter table places
    alter column destination_slug drop not null,
    add column website   text,
    add column wikidata  text,
    add column wikipedia text;

create table areas (
    id           uuid primary key default uuidv7(),
    osm_relation bigint not null,
    parent_id    uuid references areas (id) on delete cascade,
    name         text not null,
    status       text not null check (status in ('PENDING', 'FETCHING', 'READY', 'FAILED')),
    fetched_at   timestamptz,
    failed_at    timestamptz
);

-- A district with no sub-regions is both an area and its own only region.
create unique index areas_top on areas (osm_relation) where parent_id is null;
create unique index areas_region on areas (parent_id, osm_relation) where parent_id is not null;

create table area_places (
    area_id  uuid not null references areas (id) on delete cascade,
    place_id text not null references places (id),
    primary key (area_id, place_id)
);
