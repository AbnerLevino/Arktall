-- company.status é só estado operacional (DEC-RH-02): ACTIVE, SUSPENDED (bloqueio administrativo) ou CLOSED
-- (empresa encerrada). Cancelamento é fato da assinatura, não da empresa. Toda mudança fica em
-- company_status_change (V9). Editada antes do deploy zero (DEC-RH-22): trocou CANCELED por CLOSED.
create table company (
    id uuid primary key,
    legal_name varchar(200) not null,
    trade_name varchar(200),
    tax_id varchar(18) not null,
    status varchar(20) not null default 'ACTIVE'
        check (status in ('ACTIVE', 'SUSPENDED', 'CLOSED')),
    created_at timestamptz not null,
    updated_at timestamptz not null
);

-- CLOSED é definitivo: a empresa que voltar depois de encerrada é cadastrada de novo, como empresa nova. Por isso
-- o CNPJ é único só entre empresas não encerradas — o cadastro antigo fica intacto, com o mesmo CNPJ.
create unique index ux_company_tax_id on company (tax_id) where status <> 'CLOSED';
