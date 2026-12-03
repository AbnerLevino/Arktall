-- Histórico de mudanças de company.status (DEC-RH-02): motivo, autor e instante de cada mudança. Só acréscimo —
-- linha nunca é alterada nem apagada. A criação da empresa gera a primeira linha, com from_status nulo.
create table company_status_change (
    id uuid primary key,
    company_id uuid not null references company (id),
    from_status varchar(20) check (from_status in ('ACTIVE', 'SUSPENDED', 'CLOSED')),
    to_status varchar(20) not null check (to_status in ('ACTIVE', 'SUSPENDED', 'CLOSED')),
    reason text not null check (length(btrim(reason)) > 0),
    changed_by_platform_admin_id uuid not null references platform_admin (id),
    changed_at timestamptz not null,
    check (from_status is distinct from to_status)
);

create index ix_company_status_change_company on company_status_change (company_id, changed_at);

alter table company_status_change enable row level security;
alter table company_status_change force row level security;

create policy company_status_change_company_isolation on company_status_change
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
