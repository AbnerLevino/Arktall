create table membership_assignment (
    id uuid primary key,
    company_id uuid not null references company (id),
    membership_id uuid not null,
    job_title varchar(150),
    department_id uuid,
    assigned_at timestamptz not null,
    unassigned_at timestamptz,
    foreign key (membership_id, company_id) references membership (id, company_id),
    foreign key (department_id, company_id) references department (id, company_id)
);

create index ix_membership_assignment_membership on membership_assignment (membership_id);
create index ix_membership_assignment_company on membership_assignment (company_id);

alter table membership_assignment enable row level security;
alter table membership_assignment force row level security;

create policy membership_assignment_company_isolation on membership_assignment
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
