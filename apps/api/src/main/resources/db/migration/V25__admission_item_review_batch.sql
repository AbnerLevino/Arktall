-- Fatia 4 (DEC-RH-91, DEC-RH-102, DEC-RH-110): conferência item a item e devolução em lote.
--   return_draft: o RH marca "devolver" com o motivo enquanto confere; nada muda para a pessoa até ele enviar o lote.
--   submitted_by: quem enviou o item — a pessoa ou o RH (documento que chegou por fora, anexado no item).
alter table admission_item
    add column return_draft varchar(1000),
    add column return_draft_at timestamptz,
    add column submitted_by varchar(10) check (submitted_by in ('ADMITTEE', 'HR')),
    add constraint ck_admission_item_draft check (return_draft is null or status in ('SUBMITTED', 'APPROVED'));
