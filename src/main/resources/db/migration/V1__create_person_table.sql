create table person (
    id uuid primary key,
    email varchar(254) not null,
    -- Nome de exibição ("Olá, Beatriz"). Opcional: o nome civil completo mora na ficha do colaborador
    -- (employee_record), por empresa; este é o da conta global.
    name varchar(150),
    password_hash varchar(255) not null,
    created_at timestamptz not null
);

-- RI-05: um e-mail, um login, sem diferenciar maiúsculas.
create unique index ux_person_email on person (lower(email));
