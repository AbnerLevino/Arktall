-- Outbox de eventos de domínio (DEC-RH-56, confirmada em DEC-RH-68). O evento é gravado na MESMA transação da
-- operação que o gerou (contexto de RLS ativo, evento nunca se perde nem sai de uma operação desfeita) e depois
-- processado por um worker que roda empresa por empresa (CompanyScopedRunner). O payload leva só ids, datas e
-- códigos — nunca dado pessoal — porque eventos podem sair do sistema no futuro (webhooks, DEC-RH-64 item 7).
create table domain_event_outbox (
    id uuid not null,
    company_id uuid not null references company (id),
    event_type varchar(60) not null,
    aggregate_type varchar(40) not null,
    aggregate_id uuid not null,
    payload jsonb not null,
    occurred_at timestamptz not null,
    processed_at timestamptz,
    attempts integer not null default 0,
    next_attempt_at timestamptz not null,
    last_error varchar(1000),
    primary key (id),
    unique (id, company_id),
    check (attempts >= 0)
);

create index ix_outbox_pending on domain_event_outbox (company_id, next_attempt_at) where processed_at is null;
create index ix_outbox_aggregate on domain_event_outbox (aggregate_id, occurred_at);

alter table domain_event_outbox enable row level security;
alter table domain_event_outbox force row level security;

create policy domain_event_outbox_company_isolation on domain_event_outbox
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
