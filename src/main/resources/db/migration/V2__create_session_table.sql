create table session (
    id uuid primary key,
    person_id uuid not null references person (id),
    refresh_token_hash varchar(64) not null unique,
    expires_at timestamptz not null,
    revoked_at timestamptz,
    created_at timestamptz not null
);

create index idx_session_person_id on session (person_id);
