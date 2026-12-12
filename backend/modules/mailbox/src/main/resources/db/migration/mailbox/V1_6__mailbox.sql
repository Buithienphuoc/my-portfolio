-- Mailbox module: messages visitors leave, with their email and Facebook link.
CREATE TYPE message_status AS ENUM ('NEW', 'READ', 'ARCHIVED', 'SPAM');

CREATE TABLE guest_message (
    id             BIGSERIAL PRIMARY KEY,
    sender_name    VARCHAR(120) NOT NULL,
    email          VARCHAR(255) NOT NULL,
    facebook_url   VARCHAR(300),
    subject        VARCHAR(200),
    content        TEXT NOT NULL CHECK (char_length(content) BETWEEN 1 AND 5000),
    status         message_status NOT NULL DEFAULT 'NEW',
    client_ip_hash VARCHAR(64),                           -- SHA-256 of the IP, for rate limiting only
    user_agent     VARCHAR(400),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at        TIMESTAMPTZ
);
CREATE INDEX idx_guest_message_status ON guest_message(status, created_at DESC);
CREATE INDEX idx_guest_message_ip ON guest_message(client_ip_hash, created_at DESC);
