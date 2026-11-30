-- Auditoria genérica (v2 §8.2; ADMISSAO-TECNICO §7.3). Serve a admissão agora e o recrutamento depois.
-- Revisa a RI-20 do v2 (DEC-RH-69 item 12): "papel sem UPDATE/DELETE" não funciona aqui, porque o app é dono das
-- tabelas. A garantia de "só acréscimo" é um gatilho que recusa UPDATE, DELETE e TRUNCATE — vale até para o dono.
create table audit_log (
    id uuid not null,
    company_id uuid not null references company (id),
    actor_person_id uuid references person (id),
    actor_membership_id uuid,
    action varchar(40) not null,
    entity_type varchar(40) not null,
    entity_id uuid not null,
    -- Sem dado pessoal em claro: ids, códigos, motivos e, nas mudanças de ficha, só os nomes dos campos alterados.
    details jsonb not null default '{}'::jsonb,
    ip varchar(45),
    user_agent varchar(300),
    occurred_at timestamptz not null,
    primary key (id),
    foreign key (actor_membership_id, company_id) references membership (id, company_id)
);

create index ix_audit_log_entity on audit_log (company_id, entity_type, entity_id, occurred_at);

alter table audit_log enable row level security;
alter table audit_log force row level security;

create policy audit_log_company_isolation on audit_log
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

-- Função genérica reaproveitada pela imutabilidade do document (V16).
create function forbid_change() returns trigger
    language plpgsql
as $$
begin
    raise exception 'A tabela % é só de acréscimo: % não é permitido', tg_table_name, tg_op
        using errcode = 'P0001';
end;
$$;

create trigger audit_log_append_only
    before update or delete on audit_log
    for each row execute function forbid_change();

create trigger audit_log_no_truncate
    before truncate on audit_log
    for each statement execute function forbid_change();
