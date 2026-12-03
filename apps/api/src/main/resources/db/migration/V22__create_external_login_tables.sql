-- DEC-RH-81: login com Google e Microsoft. Tabelas globais (sem company_id), como person e session: a conta é da
-- pessoa, não de uma empresa.

-- Quem entra só pelo Google/Microsoft não tem senha; login por senha nessa pessoa falha como senha errada.
alter table person alter column password_hash drop not null;

-- Ligação durável conta externa → pessoa, pelo identificador do provedor (sub), que não muda. O e-mail só serve no
-- primeiro login, para achar ou criar a pessoa.
create table person_external_identity (
    id uuid primary key,
    person_id uuid not null references person (id),
    provider varchar(20) not null check (provider in ('GOOGLE', 'MICROSOFT')),
    subject varchar(255) not null,
    created_at timestamptz not null,
    constraint ux_person_external_identity_provider_subject unique (provider, subject)
);

create index idx_person_external_identity_person_id on person_external_identity (person_id);

-- Código de uso único que leva o login do provedor até as telas sem pôr token na URL: as telas trocam o código
-- pela sessão em POST /api/sessions/handoff. Só o hash fica guardado; vale 1 minuto.
create table login_handoff (
    id uuid primary key,
    person_id uuid not null references person (id),
    code_hash varchar(64) not null unique,
    expires_at timestamptz not null,
    used_at timestamptz,
    created_at timestamptz not null
);
