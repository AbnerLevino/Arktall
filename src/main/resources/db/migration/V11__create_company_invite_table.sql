-- Convite por link (DEC-RH-67). Um convite por pessoa convidada. O link carrega um token longo (empresa + 32 bytes
-- aleatórios, base64url); o banco guarda só o sha256 do token. Nenhum e-mail é enviado por enquanto: o RH copia o
-- link e manda por onde quiser (o envio por e-mail entra depois como mais um canal, com o mesmo link).
-- Finalidades: ADMISSION (o admitido entra como CANDIDATE ligado à admissão) e TEAM (convite de equipe da Fase 1,
-- passo 3 — ainda não implementado no serviço).
create table company_invite (
    id uuid not null,
    company_id uuid not null references company (id),
    token_hash varchar(64) not null,
    purpose varchar(20) not null
        check (purpose in ('TEAM', 'ADMISSION')),
    -- ADMISSION: id da admissão. Sem FK de propósito: o núcleo não aponta para um módulo; o módulo é que se
    -- pendura no núcleo (regra de integração da P-9).
    subject_id uuid,
    invitee_email varchar(254) not null,
    invitee_name varchar(150),
    created_by_membership_id uuid not null,
    created_at timestamptz not null,
    expires_at timestamptz not null,
    used_at timestamptz,
    used_by_membership_id uuid,
    revoked_at timestamptz,
    revoked_by_membership_id uuid,
    primary key (id),
    unique (id, company_id),
    unique (token_hash),
    foreign key (created_by_membership_id, company_id) references membership (id, company_id),
    foreign key (used_by_membership_id, company_id) references membership (id, company_id),
    foreign key (revoked_by_membership_id, company_id) references membership (id, company_id),
    check (purpose <> 'ADMISSION' or subject_id is not null),
    check (expires_at > created_at),
    check ((used_at is null) = (used_by_membership_id is null)),
    check (used_at is null or revoked_at is null)
);

-- No máximo um convite em aberto por (empresa, e-mail, finalidade): gerar outro revoga o anterior (serviço).
create unique index ux_company_invite_open
    on company_invite (company_id, lower(invitee_email), purpose)
    where used_at is null and revoked_at is null;

create index ix_company_invite_company on company_invite (company_id);

alter table company_invite enable row level security;
alter table company_invite force row level security;

create policy company_invite_company_isolation on company_invite
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
