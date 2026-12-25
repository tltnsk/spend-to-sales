-- the messages written for a group of customers
create table group_message (
                               id uuid primary key,
                               business_id uuid not null,
                               customer_group varchar(20) not null,    -- NEVER_BOUGHT, BOUGHT_ONCE or RETURNING
                               text text not null,
                               created_at timestamptz not null
);

-- we always look for the messages of one business
create index group_message_business_idx on group_message (business_id);