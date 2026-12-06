create table outbox_events (
    id uuid,
    type varchar(64) not null,
    version integer not null,
    attempts integer not null,
    occurred_at timestamp with time zone not null,
    last_error timestamp with time zone,
    published_at timestamp with time zone,
    payload jsonb not null,
    constraint OUTBOX_EVENT_PK primary key (id),
    constraint VALID_OUTBOX_EVENT_TYPE check (type in (
        'ACCOUNT_OPERATION'
    ))
);

create index IDX_UNPUBLISHED_EVENTS on outbox_events(published_at)
where published_at IS NULL;

create index IDX_PUBLISHED_EVENTS on outbox_events(published_at)
where published_at IS NOT NULL;
