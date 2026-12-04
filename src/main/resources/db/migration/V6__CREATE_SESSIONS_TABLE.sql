create table sessions (
    encoded_refresh_token varchar(64),
    account_id uuid not null,
    agent_name varchar(64),
    layout_engine varchar(64),
    operating_system varchar(64),
    created_at timestamp with time zone not null,
    expires_at timestamp with time zone not null,
    revoked_at timestamp with time zone,
    constraint SESSIONS_PK primary key (encoded_refresh_token)
);

create index IDX_ACCOUNT_ID on sessions(account_id);

create index IDX_REVOKED_SESSIONS on sessions(revoked_at)
where revoked_at is not null;
