create table trips (
    id               uuid primary key default uuidv7(),
    user_id          uuid not null references users (id) on delete cascade,
    title            text not null,
    origin_text      text not null,
    destination_slug text not null references destinations (slug),
    start_date       date,
    end_date         date,
    traveler_count   integer not null check (traveler_count between 1 and 20),
    budget_amount    numeric(14, 2) check (budget_amount > 0),
    currency         char(3) not null default 'INR',
    budget_scope     text check (budget_scope in ('PER_PERSON', 'TOTAL')),
    interests        text[] not null default '{}',
    notes            text,
    version          bigint not null default 0,
    created_at       timestamptz not null default now(),
    updated_at       timestamptz not null default now(),
    check ((start_date is null) = (end_date is null)),
    check (end_date >= start_date),
    check ((budget_amount is null) = (budget_scope is null))
);

create index trips_owner on trips (user_id, created_at desc);
