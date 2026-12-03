-- Uma linha por concessão de acesso de plataforma (DEC-RH-19): reconceder cria linha nova, para não apagar o
-- histórico da concessão anterior. No máximo uma concessão ativa (revoked_at nulo) por pessoa, garantido pelo
-- índice único parcial. Editada antes do deploy zero (DEC-RH-22): saiu UNIQUE (person_id), entrou revoked_by.
-- granted_by/revoked_by apontam para person (não para platform_admin) porque a primeira concessão é semeada
-- manualmente, sem um platform_admin anterior para referenciar.
create table platform_admin (
    id uuid primary key,
    person_id uuid not null references person (id),
    granted_by uuid not null references person (id),
    granted_at timestamptz not null,
    revoked_at timestamptz,
    revoked_by uuid references person (id),
    check ((revoked_at is null) = (revoked_by is null)),
    check (revoked_at is null or revoked_at >= granted_at)
);

create unique index ux_platform_admin_active_person on platform_admin (person_id) where revoked_at is null;
