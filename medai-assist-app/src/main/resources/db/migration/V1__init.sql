create table resource (
  id bigserial primary key,
  title text not null,
  created_at timestamptz not null default now()
);
create table resource_chunk (
  id bigserial primary key,
  resource_id bigint not null references resource(id) on delete cascade,
  seq int not null,
  content text not null,
  tsv tsvector generated always as (to_tsvector('english', content)) stored
);
create index resource_chunk_tsv on resource_chunk using gin(tsv);

create table surgical_case (
  id bigserial primary key,
  case_date date not null,
  title text not null,
  specialty text,
  diagnosis text,
  procedure_name text,
  age_band text,
  asa_grade int check (asa_grade between 1 and 6),
  duration_min int check (duration_min >= 0),
  blood_loss_ml int check (blood_loss_ml >= 0),
  my_role text,
  complication boolean not null default false,
  notes text,
  learning text,
  created_at timestamptz not null default now()
);

create table saved_item (
  id bigserial primary key,
  kind text not null,
  title text not null,
  content text not null,
  created_at timestamptz not null default now()
);
