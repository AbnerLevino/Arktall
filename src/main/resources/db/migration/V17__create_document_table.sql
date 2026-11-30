-- Documento gerado ou enviado, IMUTÁVEL (revisa o v2 §8.2 — ADMISSAO-TECNICO §6.1; RI-19 por gatilho, DEC-RH-69
-- item 12). Correção = documento novo com supersedes_document_id; o anterior nunca muda. Só mudam os campos de
-- retenção, guarda legal e descarte.
create table document (
    id uuid not null,
    company_id uuid not null references company (id),
    membership_id uuid not null,
    document_type_code varchar(40) not null,
    origin varchar(20) not null check (origin in ('GENERATED', 'UPLOADED')),
    file_id uuid not null,
    template_id uuid references document_template (id),
    template_version integer,
    -- Dados usados na geração (só GENERATED): reproduz o que foi impresso mesmo que a ficha mude depois.
    data_snapshot jsonb,
    supersedes_document_id uuid,
    -- Item de admissão de origem, se houver. Sem FK: o núcleo não aponta para módulo (regra da P-9).
    admission_item_id uuid,
    document_date date not null,
    -- Retenção (DA-07): política vigente na data do documento; retain_until vazio = ainda não calculável
    -- (ex.: "após o desligamento" com a pessoa ativa) ou permanente.
    retention_policy_id uuid not null references retention_policy (id),
    retention_basis_date date,
    retain_until date,
    legal_hold boolean not null default false,
    disposal_eligible_at timestamptz,
    disposed_at timestamptz,
    disposed_by_membership_id uuid,
    created_by_person_id uuid references person (id),
    created_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    foreign key (membership_id, company_id) references membership (id, company_id),
    foreign key (file_id, company_id) references stored_file (id, company_id),
    foreign key (supersedes_document_id, company_id) references document (id, company_id),
    foreign key (disposed_by_membership_id, company_id) references membership (id, company_id),
    check ((origin = 'GENERATED') = (template_id is not null)),
    check (origin = 'UPLOADED' or (template_version is not null and data_snapshot is not null)),
    check ((disposed_at is null) = (disposed_by_membership_id is null)),
    -- descarte nunca com guarda legal ligada
    check (disposed_at is null or not legal_hold)
);

-- Um documento é substituído no máximo uma vez (a cadeia de correções é linear).
create unique index ux_document_supersedes on document (supersedes_document_id)
    where supersedes_document_id is not null;
create index ix_document_membership on document (membership_id, document_type_code);
create index ix_document_admission_item on document (admission_item_id) where admission_item_id is not null;
create index ix_document_retention on document (company_id, retain_until)
    where disposed_at is null and retain_until is not null;

alter table document enable row level security;
alter table document force row level security;

create policy document_company_isolation on document
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

-- RI-19: conteúdo imutável. UPDATE só pode mexer em retenção, guarda legal e descarte; DELETE e TRUNCATE nunca.
create function document_guard_immutable() returns trigger
    language plpgsql
as $$
begin
    if (new.id, new.company_id, new.membership_id, new.document_type_code, new.origin, new.file_id,
        new.template_id, new.template_version, new.data_snapshot, new.supersedes_document_id,
        new.admission_item_id, new.document_date, new.created_by_person_id, new.created_at)
        is distinct from
       (old.id, old.company_id, old.membership_id, old.document_type_code, old.origin, old.file_id,
        old.template_id, old.template_version, old.data_snapshot, old.supersedes_document_id,
        old.admission_item_id, old.document_date, old.created_by_person_id, old.created_at) then
        raise exception 'Documento é imutável: correção é um documento novo (supersedes_document_id)'
            using errcode = 'P0001';
    end if;
    if old.disposed_at is not null then
        raise exception 'Documento já descartado não muda mais' using errcode = 'P0001';
    end if;
    return new;
end;
$$;

create trigger document_immutable
    before update on document
    for each row execute function document_guard_immutable();

create trigger document_no_delete
    before delete on document
    for each row execute function forbid_change();

create trigger document_no_truncate
    before truncate on document
    for each statement execute function forbid_change();
