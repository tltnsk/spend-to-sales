-- the advice about the channels, written by the AI
create table advice (
                        id uuid primary key,
                        business_id uuid not null,
                        text text not null,
                        created_at timestamptz not null
);
create index advice_business_idx on advice (business_id);