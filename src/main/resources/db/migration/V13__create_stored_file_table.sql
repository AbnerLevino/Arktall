-- Metadados de arquivo enviado ou gerado (DA-08, DEC-RH-69 item 5). O conteúdo fica no armazenamento (FileStorage:
-- disco local na v1), sob uma chave opaca por empresa — nunca o nome original no caminho. Nunca há link público:
-- download só pelo endpoint autorizado, que registra auditoria.
create table stored_file (
    id uuid not null,
    company_id uuid not null references company (id),
    storage_key varchar(200) not null,
    original_name varchar(255) not null,
    content_type varchar(100) not null
        check (content_type in ('application/pdf', 'image/jpeg', 'image/png', 'application/zip')),
    size_bytes bigint not null check (size_bytes > 0),
    sha256 varchar(64) not null check (length(sha256) = 64),
    uploaded_by_person_id uuid references person (id),
    created_at timestamptz not null,
    -- Descarte aprovado (retenção, A9): o conteúdo é apagado do armazenamento; os metadados ficam.
    content_deleted_at timestamptz,
    primary key (id),
    unique (id, company_id),
    unique (storage_key)
);

create index ix_stored_file_company on stored_file (company_id);

alter table stored_file enable row level security;
alter table stored_file force row level security;

create policy stored_file_company_isolation on stored_file
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
