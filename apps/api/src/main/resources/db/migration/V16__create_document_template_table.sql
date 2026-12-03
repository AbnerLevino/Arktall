-- Modelos de documento versionados (v2 §8.2), em HTML com variáveis (Thymeleaf — DEC-RH-69 item 10).
-- company_id vazio = modelo da plataforma, legível por todas as empresas; modelo da empresa só ela vê.
create table document_template (
    id uuid not null,
    company_id uuid references company (id),
    code varchar(60) not null,
    version integer not null check (version > 0),
    name varchar(150) not null,
    document_type_code varchar(40) not null,
    body text not null,
    variables_schema jsonb not null default '{}'::jsonb,
    active boolean not null default true,
    created_at timestamptz not null,
    primary key (id)
);

-- Unicidade (empresa, código, versão) tratando "da plataforma" (company_id nulo) como um valor só.
create unique index ux_document_template_version
    on document_template (coalesce(company_id, '00000000-0000-0000-0000-000000000000'::uuid), code, version);

alter table document_template enable row level security;
alter table document_template force row level security;

-- Leitura: as linhas da plataforma e as da própria empresa. Escrita: só linhas da própria empresa — o app nunca
-- cria nem altera modelo da plataforma (esses entram só por migration, antes de o RLS valer para elas).
-- Cuidado com o FORCE (mesmo raciocínio do DEC-RH-54): sem as policies por comando, a policy de leitura também
-- liberaria gravar linhas da plataforma.
create policy document_template_read on document_template for select
    using (company_id is null
           or company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy document_template_insert on document_template for insert
    with check (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy document_template_update on document_template for update
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy document_template_delete on document_template for delete
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
