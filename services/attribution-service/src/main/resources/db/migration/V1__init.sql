-- the channels of a business: Facebook, Google, Newsletter
create table channel (
                         id uuid primary key,
                         business_id uuid not null,
                         name varchar(100) not null
);

-- one channel per name
create unique index channel_business_name_idx on channel (business_id, lower(name));

-- money spent on a channel
create table ad_spend (
                          id uuid primary key,
                          business_id uuid not null,
                          upload_id uuid not null,                        -- the file it came from
                          channel_id uuid not null references channel (id),
                          campaign varchar(200),
                          spend_date date not null,
                          amount numeric(14,2) not null
);

-- one row per person
create table customer (
                          id uuid primary key,
                          business_id uuid not null,
                          email varchar(320),
                          phone varchar(20),
                          name varchar(200),
                          first_seen date not null,                       -- date of the earliest sign-up
                          first_channel_id uuid references channel (id)   -- the channel that gets the credit
);

create index customer_email_idx on customer (business_id, email);
create index customer_phone_idx on customer (business_id, phone);

-- every sign-up
create table signup (
                        id uuid primary key,
                        business_id uuid not null,
                        upload_id uuid not null,
                        customer_id uuid not null references customer (id),
                        channel_id uuid references channel (id),        -- empty if the file had no source
                        signup_date date not null
);

-- every sale
create table sale (
                      id uuid primary key,
                      business_id uuid not null,
                      upload_id uuid not null,
                      customer_id uuid references customer (id),      -- empty until we know who bought
                      sale_date date not null,
                      amount numeric(14,2) not null,                  -- negative = refund
                      email varchar(320),
                      phone varchar(20),
                      order_id varchar(100)
);

-- messages that were already saved, so a message that arrives twice is skipped
create table processed_batch (
                                 id uuid primary key,
                                 upload_id uuid not null,
                                 batch_number int not null,
                                 processed_at timestamptz not null,
                                 unique (upload_id, batch_number)
);